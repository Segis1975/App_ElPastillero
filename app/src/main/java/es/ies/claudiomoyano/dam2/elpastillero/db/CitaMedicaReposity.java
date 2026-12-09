package es.ies.claudiomoyano.dam2.elpastillero.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

import es.ies.claudiomoyano.dam2.elpastillero.clases.CitaMedica;

/**
 * Repositorio de la tabla {@code CitaMedica}. La fecha y la hora se guardan
 * como texto ({@code yyyy-MM-dd} y {@code HH:mm}), de modo que se pueden
 * ordenar directamente en SQL.
 */
public class CitaMedicaReposity {

    private static final String TABLA = CitaMedicaContract.CitaMedicaEntry.TABLE_NAME;
    private static final String ID = CitaMedicaContract.CitaMedicaEntry.COLUMN_idcita;
    private static final String ID_USUARIO =
            CitaMedicaContract.CitaMedicaEntry.COLUMN_idusuario;
    private static final String FECHA = CitaMedicaContract.CitaMedicaEntry.COLUMN_fecha;
    private static final String HORA = CitaMedicaContract.CitaMedicaEntry.COLUMN_hora;
    private static final String LUGAR = CitaMedicaContract.CitaMedicaEntry.COLUMN_lugar;
    private static final String ESPECIALISTA =
            CitaMedicaContract.CitaMedicaEntry.COLUMN_especialista;
    private static final String MEDICO =
            CitaMedicaContract.CitaMedicaEntry.COLUMN_nombremedico;
    private static final String MOTIVO = CitaMedicaContract.CitaMedicaEntry.COLUMN_motivo;
    private static final String OBSERVACIONES =
            CitaMedicaContract.CitaMedicaEntry.COLUMN_observaciones;
    private static final String ESTADO = CitaMedicaContract.CitaMedicaEntry.COLUMN_estado;

    private final BaseDatos baseDatos;

    public CitaMedicaReposity(Context context) {
        this.baseDatos = new BaseDatos(context.getApplicationContext());
    }

    public long insertar(long idUsuario, CitaMedica cita) {
        if (idUsuario <= 0 || cita == null) {
            return -1;
        }
        SQLiteDatabase db = baseDatos.getWritableDatabase();
        ContentValues valores = valoresDe(cita);
        valores.put(ID_USUARIO, idUsuario);
        return db.insert(TABLA, null, valores);
    }

    public int actualizar(long idUsuario, CitaMedica cita) {
        if (idUsuario <= 0 || cita == null || cita.id <= 0) {
            return 0;
        }
        SQLiteDatabase db = baseDatos.getWritableDatabase();
        return db.update(TABLA, valoresDe(cita),
                ID + " = ? AND " + ID_USUARIO + " = ?",
                new String[]{String.valueOf(cita.id), String.valueOf(idUsuario)});
    }

    public int borrar(long idCita, long idUsuario) {
        SQLiteDatabase db = baseDatos.getWritableDatabase();
        return db.delete(TABLA, ID + " = ? AND " + ID_USUARIO + " = ?",
                new String[]{String.valueOf(idCita), String.valueOf(idUsuario)});
    }

    public CitaMedica porId(long idCita) {
        SQLiteDatabase db = baseDatos.getReadableDatabase();
        try (Cursor c = db.query(TABLA, null, ID + " = ?",
                new String[]{String.valueOf(idCita)}, null, null, null, "1")) {
            return c.moveToFirst() ? deCursor(c) : null;
        }
    }

    public List<CitaMedica> todos(long idUsuario) {
        SQLiteDatabase db = baseDatos.getReadableDatabase();
        List<CitaMedica> lista = new ArrayList<>();
        try (Cursor c = db.query(TABLA, null,
                ID_USUARIO + " = ?", new String[]{String.valueOf(idUsuario)},
                null, null, FECHA + " ASC, " + HORA + " ASC")) {
            while (c.moveToNext()) {
                lista.add(deCursor(c));
            }
        }
        return lista;
    }

    public int contar(long idUsuario) {
        SQLiteDatabase db = baseDatos.getReadableDatabase();
        try (Cursor c = db.rawQuery("SELECT COUNT(*) FROM " + TABLA +
                " WHERE " + ID_USUARIO + " = ?", new String[]{String.valueOf(idUsuario)})) {
            return c.moveToFirst() ? c.getInt(0) : 0;
        }
    }

    private CitaMedica deCursor(Cursor c) {
        CitaMedica cita = new CitaMedica();
        cita.id = c.getLong(c.getColumnIndexOrThrow(ID));
        cita.idUsuario = c.getLong(c.getColumnIndexOrThrow(ID_USUARIO));
        cita.setFecha(c.getString(c.getColumnIndexOrThrow(FECHA)));
        cita.setHora(c.getString(c.getColumnIndexOrThrow(HORA)));
        cita.setLugar(c.getString(c.getColumnIndexOrThrow(LUGAR)));
        cita.setEspecialista(c.getString(c.getColumnIndexOrThrow(ESPECIALISTA)));
        cita.setNombremedico(c.getString(c.getColumnIndexOrThrow(MEDICO)));
        cita.setMotivo(c.getString(c.getColumnIndexOrThrow(MOTIVO)));
        cita.setObservaciones(c.getString(c.getColumnIndexOrThrow(OBSERVACIONES)));
        cita.setEstado(c.getString(c.getColumnIndexOrThrow(ESTADO)));
        return cita;
    }

    private ContentValues valoresDe(CitaMedica cita) {
        ContentValues valores = new ContentValues();
        valores.put(FECHA, cita.getFecha());
        valores.put(HORA, cita.getHora());
        valores.put(LUGAR, cita.getLugar());
        valores.put(ESPECIALISTA, cita.getEspecialista());
        valores.put(MEDICO, cita.getNombremedico());
        valores.put(MOTIVO, cita.getMotivo());
        valores.put(OBSERVACIONES, cita.getObservaciones());
        valores.put(ESTADO, cita.getEstado() == null ? "PENDIENTE" : cita.getEstado());
        return valores;
    }
}
