# Esquema de la base de datos

El proyecto usa **una única base de datos SQLite** gestionada con
`SQLiteOpenHelper` (`db/BaseDatos.java`, archivo `ElPastillero.db`, versión 3).
Todas las entidades de la aplicación viven en el mismo esquema, por lo que las
claves ajenas y el borrado en cascada funcionan de forma nativa.

Las claves ajenas se activan en `onConfigure()`:

```java
db.setForeignKeyConstraintsEnabled(true);
```

Todas las relaciones usan `ON DELETE CASCADE`: al borrar un usuario se eliminan
sus contactos, medicamentos, horarios, tomas, alertas y citas; al borrar un
medicamento se eliminan sus horarios, tomas y alertas asociadas.

Las fechas y horas se guardan como texto:

- Fecha: `yyyy-MM-dd`
- Hora: `HH:mm`
- Fecha y hora completas (alertas): `yyyy-MM-dd HH:mm`

---

## 1. `usuario`

| Columna | Tipo | Restricciones |
|---|---|---|
| `idusuario` | INTEGER | PRIMARY KEY AUTOINCREMENT |
| `nombre` | TEXT | NOT NULL |
| `dni` | TEXT | UNIQUE |
| `domicilio` | TEXT | |
| `localidad` | TEXT | |
| `codigopostal` | TEXT | |
| `provincia` | TEXT | |
| `fecha_nacimiento` | TEXT | `yyyy-MM-dd` |
| `telefono` | TEXT | |
| `email` | TEXT | UNIQUE |
| `password` | TEXT | SHA-256 en hexadecimal |
| `logado` | TEXT | `SI` / `NO` (recordar sesión) |
| `activo` | TEXT | `SI` / `NO` |

Las contraseñas nunca se guardan en claro: `Seguridad.sha256()` calcula el hash
antes de insertar y antes de comparar en el login.

---

## 2. `contacto`

Familiar o persona de confianza que recibe los avisos.

| Columna | Tipo | Restricciones |
|---|---|---|
| `id_familiar` | INTEGER | PRIMARY KEY AUTOINCREMENT |
| `id_usuario` | INTEGER | NOT NULL, FK → `usuario.idusuario` CASCADE |
| `nombre` | TEXT | NOT NULL |
| `telefono` | TEXT | |
| `email` | TEXT | |
| `recibe_alertas` | INTEGER | 0 / 1 |

**Relación:** `usuario` **1 — N** `contacto`.

---

## 3. `medicamento`

| Columna | Tipo | Descripción |
|---|---|---|
| `idMedicamento` | INTEGER PK AUTOINCREMENT | Identificador |
| `idUsuario` | INTEGER NOT NULL | FK → `usuario.idusuario` CASCADE |
| `nombre` | TEXT NOT NULL | Nombre comercial |
| `principioActivo` | TEXT | Principio activo |
| `dosis` | TEXT | Texto libre: «1 comprimido cada 8 h» |
| `unidadesPorToma` | INTEGER | Unidades descontadas en cada toma |
| `stock` | INTEGER | Unidades disponibles |
| `stockMinimo` | INTEGER | Umbral de aviso de stock bajo |
| `frecuenciaHoras` | INTEGER | Cada cuántas horas se toma |
| `tipo` | TEXT | `pastilla`, `jarabe` o `inyeccion` |
| `presentacion` | TEXT | Comprimidos, cápsulas, vial… |
| `favorito` | INTEGER | 0 / 1 (mi lista personal) |
| `valoracion` | INTEGER | 0 a 5 estrellas |
| `estado` | TEXT | `activo`, `pausado` o `finalizado` |
| `notas` | TEXT | Observaciones |
| `fechaInicio` | INTEGER | Milisegundos desde 1970 |
| `recordatorio` | INTEGER | 0 / 1 |
| `creado` | INTEGER | Milisegundos de alta |

**Relación:** `usuario` **1 — N** `medicamento`.

La lista personal de cada usuario no es una tabla aparte: se marca con
`favorito = 1`, de modo que cada medicamento pertenece ya a un único usuario.

---

## 4. `horario`

Horas habituales a las que hay que tomar cada medicamento.

| Columna | Tipo | Restricciones |
|---|---|---|
| `id_horario` | INTEGER | PRIMARY KEY AUTOINCREMENT |
| `id_medicamento` | INTEGER | NOT NULL, FK → `medicamento.idMedicamento` CASCADE |
| `fecha` | TEXT | `yyyy-MM-dd` |
| `hora` | TEXT | NOT NULL, `HH:mm` |
| `dosis` | TEXT | Dosis de esa hora |
| `dias_semana` | TEXT | `L,M,X,J,V,S,D` |
| `activo` | INTEGER | 0 / 1 |

**Relación:** `medicamento` **1 — N** `horario`.

---

## 5. `toma`

Cada toma registrada pertenece a un horario.

| Columna | Tipo | Restricciones |
|---|---|---|
| `id_toma` | INTEGER | PRIMARY KEY AUTOINCREMENT |
| `id_horario` | INTEGER | NOT NULL, FK → `horario.id_horario` CASCADE |
| `fecha` | TEXT | NOT NULL, `yyyy-MM-dd` |
| `hora_prevista` | TEXT | `HH:mm` |
| `hora_real` | TEXT | `HH:mm` o NULL |
| `estado` | TEXT | `PENDIENTE`, `TOMADA` u `OMITIDA` |
| `observaciones` | TEXT | |

**Relación:** `horario` **1 — N** `toma`.

Para listar una toma con su medicamento se hace un `JOIN`:

```sql
SELECT t.*, m.idMedicamento, m.nombre, m.unidadesPorToma
FROM toma t
JOIN horario h ON h.id_horario = t.id_horario
JOIN medicamento m ON m.idMedicamento = h.id_medicamento
WHERE m.idUsuario = ?
ORDER BY t.fecha DESC, t.hora_prevista DESC
```

Ese resultado se mapea a `clases.TomaDetalle`, que es lo que consumen los
adaptadores.

---

## 6. `alerta`

| Columna | Tipo | Restricciones |
|---|---|---|
| `id_alerta` | INTEGER | PRIMARY KEY AUTOINCREMENT |
| `id_usuario` | INTEGER | NOT NULL, FK → `usuario.idusuario` CASCADE |
| `id_medicamento` | INTEGER | FK → `medicamento.idMedicamento` CASCADE |
| `tipo` | TEXT | NOT NULL (`STOCK`, `TOMA`, `CITA`…) |
| `mensaje` | TEXT | NOT NULL |
| `fecha_hora` | TEXT | NOT NULL, `yyyy-MM-dd HH:mm` |
| `leida` | INTEGER | 0 / 1 |

**Relaciones:** `usuario` **1 — N** `alerta`; `medicamento` **1 — N**
`alerta`.

---

## 7. `CitaMedica`

| Columna | Tipo | Restricciones |
|---|---|---|
| `idcita` | INTEGER | PRIMARY KEY AUTOINCREMENT |
| `idUsuario` | INTEGER | NOT NULL, FK → `usuario.idusuario` CASCADE |
| `fecha` | TEXT | NOT NULL, `yyyy-MM-dd` |
| `hora` | TEXT | NOT NULL, `HH:mm` |
| `lugar` | TEXT | |
| `especialista` | TEXT | |
| `nombremedico` | TEXT | |
| `motivo` | TEXT | |
| `observaciones` | TEXT | |
| `estado` | TEXT | `PENDIENTE`, `REALIZADA`… |

**Relación:** `usuario` **1 — N** `CitaMedica`.

---

## 8. Resumen de relaciones

```
usuario 1──N contacto
usuario 1──N medicamento 1──N horario 1──N toma
usuario 1──N alerta
usuario 1──N CitaMedica
medicamento 1──N alerta
```

---

## 9. Acceso a los datos

Cada tabla tiene su contrato (`db/*Contract.java`) y su repositorio:

| Tabla | Contrato | Repositorio |
|---|---|---|
| `usuario` | `UsuarioContact` | `UsuarioReposity` |
| `contacto` | `ContactoContact` | `ContactoReposity` |
| `medicamento` | `MedicamentoContract` | `MedicamentoReposity` |
| `horario` | `HorarioContract` | `HorarioReposity` |
| `toma` | `TomaContract` | `TomaReposity` |
| `alerta` | `AlertaContract` | `AlertaReposity` |
| `CitaMedica` | `CitaMedicaContract` | `CitaMedicaReposity` |

Los repositorios exponen operaciones CRUD y consultas con `JOIN`. Las
actividades las ejecutan fuera del hilo principal con `AppExecutors`.

---

## 10. Datos iniciales

La primera vez que se crea la base de datos (`onCreate` → `DatosIniciales`)
se insertan:

- **Usuarios:** `Sergio` · `sergio@pastillero.es` · `1234` y `Ana` ·
  `ana@pastillero.es` · `1234`.
- **Contacto:** María Manzanera, asociada a Sergio.
- **Medicamentos de Sergio:** Paracetamol, Ibuprofeno, Omeprazol, Metformina,
  Jarabe para la tos y Vitamina D.
- **Horarios:** 8 horas de toma repartidas entre esos medicamentos.
- **Tomas:** 3 tomas del día de hoy (una ya realizada y dos pendientes).
- **Alerta:** aviso de stock bajo de Metformina.
- **Citas:** dos citas de Sergio (Medicina general y Cardiología).

Ana no tiene medicamentos ni citas: sirve para comprobar que los datos están
separados por usuario.

Al cambiar `DB_VERSION`, `onUpgrade()` elimina las tablas en orden inverso a sus
dependencias y vuelve a crearlas con los datos iniciales.
