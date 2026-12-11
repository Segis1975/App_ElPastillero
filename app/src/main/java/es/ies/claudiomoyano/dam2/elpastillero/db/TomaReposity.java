package es.ies.claudiomoyano.dam2.elpastillero.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

import es.ies.claudiomoyano.dam2.elpastillero.FechaUtil;
import es.ies.claudiomoyano.dam2.elpastillero.clases.Toma;
import es.ies.claudiomoyano.dam2.elpastillero.clases.TomaDetalle;

/**
 * Repositorio de la tabla {@code toma}.
 *
 * <p>Una toma pertenece siempre a un horario y el horario pertenece a un
 * medicamento. Por eso, para registrar una toma desde la interfaz se parte del
 * medicamento y la fecha/hora elegidas: el repositorio busca (o crea) el
 * horario correspondiente y después inserta la toma. Las consultas de listado
 * hacen el JOIN con {@code horario} y {@code medicamento} para devolver
 * {@link TomaDetalle} ya resuelto.</p>
 */
public class TomaReposity {

    private static final String TABLA = TomaContract.TomaEntry.TABLE_NAME;
    private static final String ID = TomaContract.TomaEntry.COLUMN_idtoma;
    private static final String ID_HORARIO = TomaContract.TomaEntry.COLUMN_idhorario;
    private static final String FECHA = TomaContract.TomaEntry.COLUMN_fecha;
    private static final String HORA_PREVISTA = TomaContract.TomaEntry.COLUMN_horaprevista;
    private static final String HORA_REAL = TomaContract.TomaEntry.COLUMN_horareal;
    private static final String ESTADO = TomaContract.TomaEntry.COLUMN_estado;
    private static final String OBSERVACIONES = TomaContract.TomaEntry.COLUMN_observaciones;

    private static final String TABLA_HORARIO = HorarioContract.HorarioEntry.TABLE_NAME;
    private static final String HORARIO_ID = HorarioContract.HorarioEntry.COLUMN_idhorario;
    private static final String HORARIO_ID_MEDICAMENTO =
            HorarioContract.HorarioEntry.COLUMN_idmedicamento;
    private static final String HORARIO_FECHA = HorarioContract.HorarioEntry.COLUMN_fecha;
    private static final String HORARIO_HORA = HorarioContract.HorarioEntry.COLUMN_hora;
    private static final String HORARIO_DOSIS = HorarioContract.HorarioEntry.COLUMN_dosis;
    private static final String HORARIO_DIAS = HorarioContract.HorarioEntry.COLUMN_diasSemana;
    private static final String HORARIO_ACTIVO = HorarioContract.HorarioEntry.COLUMN_activo;

    private static final String TABLA_MEDICAMENTO = MedicamentoContract.MedicamentoEntry.TABLE_NAME;
    private static final String MED_ID = MedicamentoContract.MedicamentoEntry.COLUMN_idmedicamento;
    private static final String MED_ID_USUARIO = MedicamentoContract.MedicamentoEntry.COLUMN_idusuario;
    private static final String MED_NOMBRE = MedicamentoContract.MedicamentoEntry.COLUMN_nombre;
    private static final String MED_UNIDADES = MedicamentoContract.MedicamentoEntry.COLUMN_unidadesToma;
    private static final String MED_STOCK = MedicamentoContract.MedicamentoEntry.COLUMN_stock;

    public static final String ESTADO_PENDIENTE = "PENDIENTE";
    public static final String ESTADO_TOMADA = "TOMADA";
    public static final String ESTADO_OMITIDA = "OMITIDA";

    private static final String CONSULTA_BASE =
            "SELECT t." + ID + " AS id_toma, " +
                    "t." + ID_HORARIO + " AS id_horario, " +
                    "t." + FECHA + " AS fecha, " +
                    "t." + HORA_PREVISTA + " AS hora_prevista, " +
                    "t." + HORA_REAL + " AS hora_real, " +
                    "t." + ESTADO + " AS estado, " +
                    "t." + OBSERVACIONES + " AS observaciones, " +
                    "m." + MED_ID + " AS id_medicamento, " +
                    "m." + MED_NOMBRE + " AS nombre_medicamento, " +
                    "m." + MED_UNIDADES + " AS unidades " +
                    "FROM " + TABLA + " t " +
                    "JOIN " + TABLA_HORARIO + " h ON h." + HORARIO_ID +
                    " = t." + ID_HORARIO + " " +
                    "JOIN " + TABLA_MEDICAMENTO + " m ON m." + MED_ID +
                    " = h." + HORARIO_ID_MEDICAMENTO;

    private final BaseDatos baseDatos;

    public TomaReposity(Context context) {
        this.baseDatos = new BaseDatos(context.getApplicationContext());
    }

    // ============================================================
    // CONSULTAS
    // ============================================================

    /** Todas las tomas de un usuario, de la más reciente a la más antigua. */
    public List<TomaDetalle> todos(long idUsuario) {
        return consultar(CONSULTA_BASE +
                        " WHERE m." + MED_ID_USUARIO + " = ?" +
                        " ORDER BY t." + FECHA + " DESC, t." + HORA_PREVISTA + " DESC",
                new String[]{String.valueOf(idUsuario)});
    }

    /** Todas las tomas de la base de datos (sin filtrar por usuario). */
    public List<TomaDetalle> todos() {
        return consultar(CONSULTA_BASE +
                        " ORDER BY t." + FECHA + " DESC, t." + HORA_PREVISTA + " DESC",
                null);
    }

    /** Tomas de un medicamento concreto. */
    public List<TomaDetalle> porMedicamento(long idMedicamento) {
        return consultar(CONSULTA_BASE +
                        " WHERE m." + MED_ID + " = ?" +
                        " ORDER BY t." + FECHA + " DESC, t." + HORA_PREVISTA + " DESC",
                new String[]{String.valueOf(idMedicamento)});
    }

    /** Tomas de un día concreto ({@code yyyy-MM-dd}). */
    public List<TomaDetalle> porFecha(long idUsuario, String fecha) {
        return consultar(CONSULTA_BASE +
                        " WHERE m." + MED_ID_USUARIO + " = ? AND t." + FECHA + " = ?" +
                        " ORDER BY t." + HORA_PREVISTA + " ASC",
                new String[]{String.valueOf(idUsuario), fecha});
    }

    /** Número de tomas pendientes del usuario (para el resumen de Inicio). */
    public int contarPendientes(long idUsuario) {
        String sql = "SELECT COUNT(*) FROM " + TABLA + " t " +
                "JOIN " + TABLA_HORARIO + " h ON h." + HORARIO_ID + " = t." + ID_HORARIO + " " +
                "JOIN " + TABLA_MEDICAMENTO + " m ON m." + MED_ID +
                " = h." + HORARIO_ID_MEDICAMENTO + " " +
                "WHERE m." + MED_ID_USUARIO + " = ? AND t." + ESTADO + " = ?";
        return consultarEntero(sql, new String[]{
                String.valueOf(idUsuario), ESTADO_PENDIENTE});
    }

    /**
     * Tomas pendientes de un usuario ordenadas de la más próxima a la más
     * lejana. Es la consulta que usa el servicio de recordatorios.
     */
    public List<TomaDetalle> pendientes(long idUsuario) {
        return consultar(CONSULTA_BASE +
                        " WHERE m." + MED_ID_USUARIO + " = ? AND t." + ESTADO + " = ?" +
                        " ORDER BY t." + FECHA + " ASC, t." + HORA_PREVISTA + " ASC",
                new String[]{String.valueOf(idUsuario), ESTADO_PENDIENTE});
    }

    /** Devuelve una toma por su id, o null si no existe. */
    public Toma porId(long idToma) {
        SQLiteDatabase db = baseDatos.getReadableDatabase();
        try (Cursor c = db.query(TABLA, null, ID + " = ?",
                new String[]{String.valueOf(idToma)}, null, null, null)) {
            return c.moveToFirst() ? deCursor(c) : null;
        }
    }

    // ============================================================
    // ALTA
    // ============================================================

    /**
     * Registra una toma para el medicamento indicado en la fecha y hora dadas.
     * Si no existe un horario para ese medicamento y esa hora se crea uno.
     *
     * @param idMedicamento medicamento al que pertenece la toma
     * @param millis        fecha y hora elegidas
     * @return id de la toma creada, o -1 si no se pudo insertar
     */
    public long insertarToma(long idMedicamento, long millis) {
        if (idMedicamento <= 0) {
            return -1;
        }

        String fecha = FechaUtil.textoFecha(millis);
        String hora = FechaUtil.textoHora(millis);

        SQLiteDatabase db = baseDatos.getWritableDatabase();
        db.beginTransaction();
        try {
            long idHorario = buscarOCrearHorario(db, idMedicamento, fecha, hora);

            ContentValues valores = new ContentValues();
            valores.put(ID_HORARIO, idHorario);
            valores.put(FECHA, fecha);
            valores.put(HORA_PREVISTA, hora);
            valores.putNull(HORA_REAL);
            valores.put(ESTADO, ESTADO_PENDIENTE);
            valores.put(OBSERVACIONES, "");

            long id = db.insert(TABLA, null, valores);
            db.setTransactionSuccessful();
            return id;
        } catch (Exception e) {
            return -1;
        } finally {
            db.endTransaction();
        }
    }

    /**
     * Inserta una toma ya construida. Se conserva el nombre histórico
     * {@code insertar} para no romper el código que ya lo usaba; el
     * {@code idUsuario} no se almacena en la tabla (se deduce del horario).
     */
    public long insertar(long idUsuario, Toma toma) {
        if (toma == null) {
            return -1;
        }
        if (toma.idHorario <= 0) {
            return -1;
        }

        SQLiteDatabase db = baseDatos.getWritableDatabase();
        ContentValues valores = valoresDe(toma);
        valores.put(ID_HORARIO, toma.idHorario);
        return db.insert(TABLA, null, valores);
    }

    public long insertar(Toma toma) {
        return insertar(-1, toma);
    }

    // ============================================================
    // ACTUALIZACIÓN Y BORRADO
    // ============================================================

    /** Actualiza los datos de una toma existente. */
    public int actualizar(Toma toma) {
        if (toma == null || toma.id <= 0) {
            return 0;
        }
        SQLiteDatabase db = baseDatos.getWritableDatabase();
        return db.update(TABLA, valoresDe(toma), ID + " = ?",
                new String[]{String.valueOf(toma.id)});
    }

    /**
     * Marca o desmarca una toma como realizada. Ajusta el stock del
     * medicamento asociado para que no se descuente dos veces.
     */
    public boolean marcarTomada(long idToma, boolean tomada) {
        if (idToma <= 0) {
            return false;
        }

        SQLiteDatabase db = baseDatos.getWritableDatabase();
        db.beginTransaction();
        try {
            String estadoAnterior = null;
            long idMedicamento = -1;
            int unidades = 1;

            String sql = "SELECT t." + ESTADO + ", m." + MED_ID + ", m." + MED_UNIDADES +
                    " FROM " + TABLA + " t " +
                    "JOIN " + TABLA_HORARIO + " h ON h." + HORARIO_ID +
                    " = t." + ID_HORARIO + " " +
                    "JOIN " + TABLA_MEDICAMENTO + " m ON m." + MED_ID +
                    " = h." + HORARIO_ID_MEDICAMENTO + " " +
                    "WHERE t." + ID + " = ?";

            try (Cursor c = db.rawQuery(sql, new String[]{String.valueOf(idToma)})) {
                if (c.moveToFirst()) {
                    estadoAnterior = c.getString(0);
                    idMedicamento = c.getLong(1);
                    unidades = Math.max(1, c.getInt(2));
                }
            }

            if (estadoAnterior == null) {
                return false;
            }

            boolean estabaTomada = ESTADO_TOMADA.equalsIgnoreCase(estadoAnterior);

            ContentValues valores = new ContentValues();
            valores.put(ESTADO, tomada ? ESTADO_TOMADA : ESTADO_PENDIENTE);
            if (tomada) {
                valores.put(HORA_REAL, FechaUtil.textoHora(System.currentTimeMillis()));
            } else {
                valores.putNull(HORA_REAL);
            }
            db.update(TABLA, valores, ID + " = ?", new String[]{String.valueOf(idToma)});

            if (tomada && !estabaTomada) {
                db.execSQL("UPDATE " + TABLA_MEDICAMENTO +
                                " SET " + MED_STOCK + " = CASE WHEN " + MED_STOCK +
                                " >= ? THEN " + MED_STOCK + " - ? ELSE 0 END" +
                                " WHERE " + MED_ID + " = ?",
                        new Object[]{unidades, unidades, idMedicamento});
            } else if (!tomada && estabaTomada) {
                db.execSQL("UPDATE " + TABLA_MEDICAMENTO +
                                " SET " + MED_STOCK + " = " + MED_STOCK + " + ?" +
                                " WHERE " + MED_ID + " = ?",
                        new Object[]{unidades, idMedicamento});
            }

            db.setTransactionSuccessful();
            return true;
        } catch (Exception e) {
            return false;
        } finally {
            db.endTransaction();
        }
    }

    /** Elimina una toma. No devuelve stock: el borrado no altera existencias. */
    public int borrar(long idToma) {
        SQLiteDatabase db = baseDatos.getWritableDatabase();
        return db.delete(TABLA, ID + " = ?", new String[]{String.valueOf(idToma)});
    }

    public int borrar(Toma toma) {
        return toma == null ? 0 : borrar(toma.id);
    }

    /** Elimina todas las tomas de un medicamento. */
    public int borrarDeMedicamento(long idMedicamento) {
        SQLiteDatabase db = baseDatos.getWritableDatabase();
        String sql = "DELETE FROM " + TABLA + " WHERE " + ID_HORARIO + " IN (" +
                "SELECT " + HORARIO_ID + " FROM " + TABLA_HORARIO +
                " WHERE " + HORARIO_ID_MEDICAMENTO + " = ?)";
        db.execSQL(sql, new Object[]{idMedicamento});
        return 0;
    }

    // ============================================================
    // AUXILIARES
    // ============================================================

    private long buscarOCrearHorario(SQLiteDatabase db, long idMedicamento,
                                     String fecha, String hora) {
        try (Cursor c = db.query(TABLA_HORARIO,
                new String[]{HORARIO_ID},
                HORARIO_ID_MEDICAMENTO + " = ? AND " + HORARIO_HORA + " = ?",
                new String[]{String.valueOf(idMedicamento), hora},
                null, null, HORARIO_ID + " ASC", "1")) {
            if (c.moveToFirst()) {
                return c.getLong(0);
            }
        }

        ContentValues valores = new ContentValues();
        valores.put(HORARIO_ID_MEDICAMENTO, idMedicamento);
        valores.put(HORARIO_FECHA, fecha);
        valores.put(HORARIO_HORA, hora);
        valores.put(HORARIO_DOSIS, "1");
        valores.put(HORARIO_DIAS, "L,M,X,J,V,S,D");
        valores.put(HORARIO_ACTIVO, 1);
        return db.insert(TABLA_HORARIO, null, valores);
    }

    private List<TomaDetalle> consultar(String sql, String[] argumentos) {
        SQLiteDatabase db = baseDatos.getReadableDatabase();
        List<TomaDetalle> lista = new ArrayList<>();

        try (Cursor c = db.rawQuery(sql, argumentos)) {
            while (c.moveToNext()) {
                lista.add(deCursorDetalle(c));
            }
        }
        return lista;
    }

    private int consultarEntero(String sql, String[] argumentos) {
        SQLiteDatabase db = baseDatos.getReadableDatabase();
        try (Cursor c = db.rawQuery(sql, argumentos)) {
            return c.moveToFirst() ? c.getInt(0) : 0;
        }
    }

    private TomaDetalle deCursorDetalle(Cursor c) {
        Toma toma = new Toma();
        toma.id = c.getLong(c.getColumnIndexOrThrow("id_toma"));
        toma.idHorario = c.getLong(c.getColumnIndexOrThrow("id_horario"));
        toma.fecha = c.getString(c.getColumnIndexOrThrow("fecha"));
        toma.horaPrevista = c.getString(c.getColumnIndexOrThrow("hora_prevista"));
        toma.horaReal = c.getString(c.getColumnIndexOrThrow("hora_real"));
        toma.estado = c.getString(c.getColumnIndexOrThrow("estado"));
        toma.observaciones = c.getString(c.getColumnIndexOrThrow("observaciones"));

        long idMedicamento = c.getLong(c.getColumnIndexOrThrow("id_medicamento"));
        String nombre = c.getString(c.getColumnIndexOrThrow("nombre_medicamento"));
        int unidades = Math.max(1, c.getInt(c.getColumnIndexOrThrow("unidades")));
        long fechaHora = FechaUtil.desdeTexto(toma.fecha, toma.horaPrevista);

        TomaDetalle detalle = new TomaDetalle(toma, idMedicamento, nombre, unidades, fechaHora);
        detalle.tomada = toma.isTomada();
        return detalle;
    }

    private Toma deCursor(Cursor c) {
        Toma toma = new Toma();
        toma.id = c.getLong(c.getColumnIndexOrThrow(ID));
        toma.idHorario = c.getLong(c.getColumnIndexOrThrow(ID_HORARIO));
        toma.fecha = c.getString(c.getColumnIndexOrThrow(FECHA));
        toma.horaPrevista = c.getString(c.getColumnIndexOrThrow(HORA_PREVISTA));
        toma.horaReal = c.getString(c.getColumnIndexOrThrow(HORA_REAL));
        toma.estado = c.getString(c.getColumnIndexOrThrow(ESTADO));
        toma.observaciones = c.getString(c.getColumnIndexOrThrow(OBSERVACIONES));
        return toma;
    }

    private ContentValues valoresDe(Toma toma) {
        ContentValues valores = new ContentValues();
        valores.put(FECHA, toma.fecha);
        valores.put(HORA_PREVISTA, toma.horaPrevista);
        if (toma.horaReal == null) {
            valores.putNull(HORA_REAL);
        } else {
            valores.put(HORA_REAL, toma.horaReal);
        }
        valores.put(ESTADO, toma.estado == null ? ESTADO_PENDIENTE : toma.estado);
        valores.put(OBSERVACIONES, toma.observaciones);
        return valores;
    }
}
