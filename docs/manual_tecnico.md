# Manual técnico

## Introducción

Documentación de las decisiones de diseño y de los puntos clave del código de
**El Pastillero**, la aplicación Android del proyecto de la 1.ª evaluación de PMDM.

El manual está pensado para que cualquier persona que conozca Java y Android pueda
entender cómo está organizado el proyecto, dónde está cada pieza y por qué se tomaron
las decisiones principales: una base de datos SQLite única, consultas fuera del hilo
principal, estado conservado al girar la pantalla e internacionalización completa.

## 1. Arquitectura general

La aplicación sigue una separación sencilla en capas, sin librerías de inyección de
dependencias para que el código sea fácil de leer en el contexto de clase:

```
┌──────────────────────────────────────────────┐
│ Presentación   Activities, Adapters, Dialogs │
├──────────────────────────────────────────────┤
│ Acceso a datos BaseDatos + repositorios      │
├──────────────────────────────────────────────┤
│ Modelo         Medicamento, Toma, Usuario…   │
├──────────────────────────────────────────────┤
│ Utilidades     Sesion, AppExecutors, Fecha…  │
└──────────────────────────────────────────────┘
```

### Paquetes Java

| Paquete | Contenido |
|---|---|
| `elpastillero` | Actividades, `BaseActivity`, `Sesion`, `AppExecutors`, `Seguridad`, `FechaUtil` |
| `elpastillero.clases` | Modelos: `Usuario`, `Contacto`, `Medicamento`, `Horario`, `Toma`, `TomaDetalle`, `Alerta`, `CitaMedica` |
| `elpastillero.db` | `BaseDatos` (`SQLiteOpenHelper`), contratos (`*Contract`) y repositorios (`*Reposity`) |
| `elpastillero.adapter` | Adaptadores de RecyclerView |
| `elpastillero.dialog` | `DialogFechaHora` y `DialogConfirmar` |

## 2. Hilos y trabajo en segundo plano

Ninguna consulta a base de datos se ejecuta en el hilo de interfaz. `AppExecutors` ofrece
dos operaciones:

```java
// Ejecuta una tarea en el hilo IO (sin devolver resultado)
AppExecutors.io(() -> ...);

// Ejecuta una tarea en el hilo IO y entrega el resultado en el hilo principal
AppExecutors.io(() -> db.login(email, password), usuario -> { ... });
```

- Hay **un único hilo IO** (`Executors.newSingleThreadExecutor()`), lo que evita
  condiciones de carrera entre consultas y escrituras y serializa el acceso a SQLite.
- El resultado se publica con un `Handler` del `Looper` principal.
- Todas las llamadas de vuelta comprueban `isFinishing()` / `isDestroyed()` antes de tocar
  la interfaz, para no actualizar una pantalla que ya se ha cerrado.

Ejemplo real en `MedicamentoListActivity`:

```java
AppExecutors.io(() -> repositorio.todos(idUsuario), lista -> {
    if (isFinishing() || isDestroyed()) return;
    datos.clear();
    datos.addAll(lista);
    ordenarYMostrar();
});
```

## 3. Base de datos SQLite

Toda la aplicación comparte una única base de datos, `ElPastillero.db`, definida
en `db/BaseDatos.java` (`DB_VERSION = 3`). El esquema completo está en
[`esquema_bd.md`](esquema_bd.md).

- Tablas: `usuario`, `contacto`, `medicamento`, `horario`, `toma`, `alerta` y
  `CitaMedica`.
- Claves ajenas activadas en `onConfigure()` con
  `setForeignKeyConstraintsEnabled(true)`.
- Todas las relaciones usan `ON DELETE CASCADE`: al borrar un usuario se eliminan
  sus datos y al borrar un medicamento se eliminan sus horarios, tomas y alertas.
- Fechas como texto `yyyy-MM-dd`, horas como `HH:mm`.

Cada tabla tiene su contrato y su repositorio:

| Tabla | Contrato | Repositorio |
|---|---|---|
| `usuario` | `UsuarioContact` | `UsuarioReposity` |
| `contacto` | `ContactoContact` | `ContactoReposity` |
| `medicamento` | `MedicamentoContract` | `MedicamentoReposity` |
| `horario` | `HorarioContract` | `HorarioReposity` |
| `toma` | `TomaContract` | `TomaReposity` |
| `alerta` | `AlertaContract` | `AlertaReposity` |
| `CitaMedica` | `CitaMedicaContract` | `CitaMedicaReposity` |

La relación principal es `medicamento` **1-N** `horario` **1-N** `toma`. Para
listar una toma con su medicamento, `TomaReposity` hace un `JOIN` de las tres
tablas y devuelve `clases.TomaDetalle`, que es lo que consumen los adaptadores:

```sql
SELECT t.*, m.idMedicamento, m.nombre, m.unidadesPorToma
FROM toma t
JOIN horario h ON h.id_horario = t.id_horario
JOIN medicamento m ON m.idMedicamento = h.id_medicamento
WHERE m.idUsuario = ?
```

La lista personal de cada usuario se resuelve con el campo
`medicamento.favorito`, ya que cada medicamento pertenece a un único usuario.

La carga inicial se hace de forma **síncrona** en `onCreate`, a través de
`DatosIniciales.sembrar(db)`: dos usuarios, seis medicamentos, ocho horarios,
tres tomas, una alerta y dos citas. Así la primera consulta de la interfaz ya
encuentra datos.

## 4. Sesión y preferencias

`Sesion` centraliza `SharedPreferences`:

| Clave | Uso |
|---|---|
| `idUsuario`, `nombre`, `email` | Identidad del usuario activo |
| `recordar` | Entrada automática |
| `escalaLetra` | Factor de tamaño de letra (0,8 – 1,4) |
| `notificaciones` | Avisos de las tomas (activados por defecto) |
| `tema` | 0 sistema, 1 claro, 2 oscuro |

`Sesion.activa()` comprueba si hay sesión iniciada. `Sesion.cerrar()` borra la identidad
pero conserva las preferencias de accesibilidad.

## 5. Accesibilidad

`BaseActivity` aplica la escala de letra a **todas** las pantallas:

```java
@Override
protected void attachBaseContext(Context newBase) {
    Configuration c = new Configuration(newBase.getResources().getConfiguration());
    c.fontScale = Sesion.escalaLetra(newBase);
    super.attachBaseContext(newBase.createConfigurationContext(c));
}
```

Como se aplica en `attachBaseContext`, el cambio afecta a los textos de la actividad, los
diálogos y los menús. Al soltar la `SeekBar` de Ajustes se guarda el valor y se llama a
`recreate()`.

El tema claro/oscuro se resuelve con `AppCompatDelegate.setDefaultNightMode(...)` y una
carpeta `values-night/colors.xml`.

## 6. Rotación de pantalla

| Pantalla | Qué se conserva |
|---|---|
| `MedicamentoEdicionActivity` | `fechaMillis`, el tipo y la presentación de los dos Spinner encadenados; además evita recargar el formulario si ya hay estado guardado |
| `CitaEdicionActivity` | `fechaHora` en `onSaveInstanceState` |
| `MedicamentoListActivity` | `id` del medicamento pendiente de borrar, el texto de búsqueda y el criterio de ordenación |
| `CitaListActivity` | `id` de la cita pendiente de borrar |
| `AjustesActivity` | Confirmación de borrado de cuenta pendiente |
| `TomaListActivity` | `id` y cantidad del medicamento elegido mientras está abierto el diálogo de fecha y hora |
| `DialogFechaHora` | Año, mes, día, hora y minuto seleccionados en los pickers |

Los diálogos se guardan el identificador, no el objeto: tras rotar, la actividad vuelve a
consultar la base de datos y la operación sigue funcionando.

Los `EditText`, `SeekBar`, `RatingBar`, `RadioButton`, `Switch` y `Spinner` conservan su
valor automáticamente porque tienen `android:id`. Lo que Android no puede deducir solo
(la fecha elegida, la presentación del spinner o el medicamento de una toma) se guarda a
mano en `onSaveInstanceState`.

## 7. Diálogos

- `DialogFechaHora`: `DialogFragment` con un `DatePicker` y un `TimePicker` en modo
  *spinner*. Devuelve año, mes, día, hora y minuto mediante la interfaz
  `OnFechaHoraListener`. Al girar la pantalla conserva la fecha y la hora que el usuario
  acababa de elegir.
- `DialogConfirmar`: `DialogFragment` reutilizable con el mensaje y el título recibidos por
  argumentos. La actividad que lo abre implementa `OnConfirmarListener`.

Ambos se crean con `newInstance(...)` y `show(getSupportFragmentManager(), tag)`, por lo que
el sistema los restaura solo tras una rotación.

## 8. Recursos e internacionalización

- **Textos**: `values/strings.xml` (español, idioma por defecto) y `values-en/strings.xml`.
  Las dos listas tienen exactamente las mismas claves.
- **Arrays**: `values/arrays.xml` y `values-en/arrays.xml` (tipos, presentaciones y
  especialidades).
- **Colores**: `values/colors.xml` y `values-night/colors.xml`.
- **Estilos**: `Theme.ElPastillero`, `Estilo.Titulo`, `Estilo.Tarjeta`, `Estilo.Etiqueta`.
- **Iconos**: vectores en `drawable/`; icono adaptativo en `mipmap-anydpi-v26` y versiones
  de respaldo en `mipmap-mdpi` … `mipmap-xxxhdpi`.

No hay ningún texto literal visible en los layouts: todo pasa por `strings.xml`.

## 9. Tipos de layout usados

| Tipo | Dónde |
|---|---|
| `DrawerLayout` | `activity_main.xml` |
| `ConstraintLayout` | login, listados y lista personal |
| `LinearLayout` | formularios, tarjetas, cabecera del menú |
| `TableLayout` + `TableRow` | ficha del medicamento |
| `ScrollView` / `NestedScrollView` | formularios y detalle |
| `CardView` | todas las tarjetas de los listados |

## 10. Componentes de interfaz

**Básicos**: `TextView`, `EditText`, `Button`, `ImageView`, `Spinner`, `CheckBox`,
`RadioButton`, `ProgressBar`, `SeekBar`, `RatingBar`, `DatePicker`, `TimePicker`.

**Avanzados**: `RecyclerView` con `CardView`, `NavigationView` + `DrawerLayout`,
`MaterialToolbar`, `FloatingActionButton`, `SwitchMaterial`, `SearchView`, `DialogFragment`.

## 11. Menús

- **Menú de opciones** en cada pantalla principal: buscar, ordenar, añadir, editar,
  eliminar y acerca de.
- **Menú contextual** por pulsación larga en todas las tarjetas:
  `menu_contextual_medicamento`, `menu_contextual_toma` y `menu_contextual_cita`.
- **Menú lateral** (`menu_drawer.xml`) con 9 entradas.

La pantalla principal usa `Theme.ElPastillero.SinActionBar` y una `MaterialToolbar`
propia dentro de `activity_main.xml`. Así la toolbar y el `DrawerLayout` no se solapan:
el `ActionBarDrawerToggle` se engancha a la toolbar y la cabecera del menú (avatar,
nombre y correo) se ve completa.

Los adaptadores implementan `View.OnCreateContextMenuListener`; la actividad recoge la
selección en `onContextItemSelected` y consulta el elemento seleccionado con
`adapter.getSeleccionado()`.

## 12. Seguridad

`Seguridad.sha256()` guarda el hash de la contraseña en hexadecimal y compara hashes en el
login. Nunca se almacena la contraseña en claro.

> Nota académica: para un producto real convendría un algoritmo lento con sal (bcrypt,
> scrypt o Argon2). SHA-256 se ha elegido aquí por simplicidad y porque no añade
> dependencias.

## 13. Estructura de los repositorios

Métodos principales:

| Repositorio | Métodos |
|---|---|
| `UsuarioReposity` | `insertar`, `buscarEntrada`, `buscarUsuario`, `buscarnombre`, `ponerLogado`, `actualizarUsuario`, `actualizarPerfil`, `borrarUsuario`, `existeEmail`, `emailEnUso`, `todos` |
| `MedicamentoReposity` | `todos`, `buscar`, `porId`, `favoritos`, `stockBajo`, `insertar`, `actualizar`, `borrar`, `descontarStock`, `devolverStock` |
| `TomaReposity` | `todos`, `porMedicamento`, `porFecha`, `contarPendientes`, `insertarToma`, `marcarTomada`, `borrar` |
| `HorarioReposity` | `insertar`, `actualizar`, `borrar`, `porMedicamento`, `porMedicamentoYHora` |
| `CitaMedicaReposity` | `insertar`, `actualizar`, `borrar`, `porId`, `todos`, `contar` |
| `ContactoReposity` | `insertar`, `buscarContacto`, `todos`, `modificar`, `borrar` |
| `AlertaReposity` | `insertar`, `todas`, `noLeidas`, `contarNoLeidas`, `marcarLeida`, `borrar` |

Todos los `Cursor` se cierran con `try-with-resources`.

## 14. Cómo ampliar la aplicación

- **Nuevo campo en una tabla**: añadirlo al contrato, a la sentencia `CREATE TABLE` de
  `BaseDatos`, al modelo de `clases` y al repositorio correspondiente; después subir
  `DB_VERSION`.
- **Nueva pantalla**: crear la actividad, heredar de `BaseActivity`, registrarla en
  `AndroidManifest.xml` y añadir su entrada en `menu_drawer.xml` si procede.
- **Nuevo idioma**: duplicar `values/strings.xml` en `values-xx/strings.xml`.
- **Recordatorios de tomas**: `RecordatorioTomas` programa una alarma con
  `AlarmManager` 5 minutos antes de cada toma pendiente; `RecordatorioReceiver`
  comprueba que siga pendiente y publica la notificación, y `ReinicioReceiver`
  vuelve a programarlas tras reiniciar el dispositivo o actualizar la app
  (requiere `POST_NOTIFICATIONS` en Android 13+ y `SCHEDULE_EXACT_ALARM`).

## 15. Comprobaciones realizadas

- **Compilación real con Gradle**: `gradlew assembleDebug` termina con
  `BUILD SUCCESSFUL` (AGP 9.4.1, Gradle 9.6.0, JDK 17).
- Las referencias `R.string`, `R.id`, `R.layout`, `R.menu`, `R.drawable`, `R.array`,
  `R.color`, `R.dimen` y `R.style` del código existen en los recursos.
- Las claves de `values/strings.xml` y `values-en/strings.xml` coinciden una a una,
  y los `plurals` de unidades existen en los dos idiomas.
- Todas las actividades declaradas en el `AndroidManifest.xml` tienen su clase Java.
- Los layouts y los menús se analizan sin errores.
- No queda ningún texto visible escrito a mano en los layouts ni en el código Java.

## 16. Bibliografía y webgrafía

- Documentación oficial de Android Developers: <https://developer.android.com/docs>
- Guía de SQLite en Android: <https://developer.android.com/training/data-storage/sqlite>
- Guía de `SQLiteOpenHelper`: <https://developer.android.com/reference/android/database/sqlite/SQLiteOpenHelper>
- RecyclerView: <https://developer.android.com/develop/ui/views/layout/recyclerview>
- Navigation Drawer: <https://developer.android.com/develop/ui/views/navigation/navigation-drawer>
- `DialogFragment`: <https://developer.android.com/guide/fragments/dialogs>
- Material Components for Android: <https://m3.material.io/>
- Documentación de Java 17: <https://docs.oracle.com/en/java/javase/17/docs/api/>
- Apuntes y prácticas de la asignatura PMDM (IES Claudio Moyano, curso 2026-27).

## 17. Herramientas de IA utilizadas

Para la revisión final del proyecto se ha usado un agente de IA (OpenCode) como apoyo:

- **Qué se pidió**: revisar el proyecto contra el enunciado, detectar huecos y errores,
  y generar la documentación y los manuales en PDF.
- **Qué se revisó a mano**: el diseño de las pantallas, las decisiones de base de datos,
  los datos de ejemplo y todas las pruebas en el emulador.
- **Qué se corrigió tras la revisión**: el estado de los Spinner al girar la pantalla,
  la fecha del `DialogFechaHora` al rotar, el medicamento elegido en el alta de tomas,
  la búsqueda y el orden del listado, y la internacionalización de las credenciales
  de demostración.
- **Criterio**: la IA no ha decidido la arquitectura ni los datos; ha servido para
  localizar defectos concretos y para redactar documentación a partir del código real.
