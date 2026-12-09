package es.ies.claudiomoyano.dam2.elpastillero.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

import es.ies.claudiomoyano.dam2.elpastillero.clases.Alerta;

/** Repositorio de la tabla {@code alerta} (avisos de stock, tomas, citas...). */
public class AlertaReposity {

    private static final String TABLA = AlertaContract.AlertaEntry.TABLE_NAME;
    private static final String ID = AlertaContract.AlertaEntry.COLUMN_idalerta;
    private static final String ID_USUARIO = AlertaContract.AlertaEntry.COLUMN_idusuario;
    private static final String ID_MEDICAMENTO =
            AlertaContract.AlertaEntry.COLUMN_idmedicamento;
    private static final String TIPO = AlertaContract.AlertaEntry.COLUMN_tipo;
    private static final String MENSAJE = AlertaContract.AlertaEntry.COLUMN_mensaje;
    private static final String FECHA_HORA = AlertaContract.AlertaEntry.COLUMN_fechahora;
    private static final String LEIDA = AlertaContract.AlertaEntry.COLUMN_leida;

    private final BaseDatos baseDatos;

    public AlertaReposity(Context context) {
        this.baseDatos = new BaseDatos(context.getApplicationContext());
    }

    public long insertar(long idUsuario, Alerta alerta) {
        if (idUsuario <= 0 || alerta == null) {
            return -1;
        }
        SQLiteDatabase db = baseDatos.getWritableDatabase();
        ContentValues valores = new ContentValues();
        valores.put(ID_USUARIO, idUsuario);
        if (alerta.idMedicamento > 0) {
            valores.put(ID_MEDICAMENTO, alerta.idMedicamento);
        } else {
            valores.putNull(ID_MEDICAMENTO);
        }
        valores.put(TIPO, alerta.getTipo());
        valores.put(MENSAJE, alerta.getMensaje());
        valores.put(FECHA_HORA, alerta.getFechahora());
        valores.put(LEIDA, esLeida(alerta.getLeida()) ? 1 : 0);
        return db.insert(TABLA, null, valores);
    }

    public List<Alerta> todas(long idUsuario) {
        SQLiteDatabase db = baseDatos.getReadableDatabase();
        List<Alerta> lista = new ArrayList<>();
        try (Cursor c = db.query(TABLA, null,
                ID_USUARIO + " = ?", new String[]{String.valueOf(idUsuario)},
                null, null, FECHA_HORA + " DESC")) {
            while (c.moveToNext()) {
                lista.add(deCursor(c));
            }
        }
        return lista;
    }

    public List<Alerta> noLeidas(long idUsuario) {
        SQLiteDatabase db = baseDatos.getReadableDatabase();
        List<Alerta> lista = new ArrayList<>();
        try (Cursor c = db.query(TABLA, null,
                ID_USUARIO + " = ? AND " + LEIDA + " = 0",
                new String[]{String.valueOf(idUsuario)},
                null, null, FECHA_HORA + " DESC")) {
            while (c.moveToNext()) {
                lista.add(deCursor(c));
            }
        }
        return lista;
    }

    public int contarNoLeidas(long idUsuario) {
        SQLiteDatabase db = baseDatos.getReadableDatabase();
        try (Cursor c = db.rawQuery("SELECT COUNT(*) FROM " + TABLA +
                        " WHERE " + ID_USUARIO + " = ? AND " + LEIDA + " = 0",
                new String[]{String.valueOf(idUsuario)})) {
            return c.moveToFirst() ? c.getInt(0) : 0;
        }
    }

    public int marcarLeida(long idAlerta) {
        SQLiteDatabase db = baseDatos.getWritableDatabase();
        ContentValues valores = new ContentValues();
        valores.put(LEIDA, 1);
        return db.update(TABLA, valores, ID + " = ?",
                new String[]{String.valueOf(idAlerta)});
    }

    public int borrar(long idAlerta, long idUsuario) {
        SQLiteDatabase db = baseDatos.getWritableDatabase();
        return db.delete(TABLA, ID + " = ? AND " + ID_USUARIO + " = ?",
                new String[]{String.valueOf(idAlerta), String.valueOf(idUsuario)});
    }

    private boolean esLeida(String valor) {
        return "1".equals(valor) || "SI".equalsIgnoreCase(valor)
                || "true".equalsIgnoreCase(valor);
    }

    private Alerta deCursor(Cursor c) {
        Alerta alerta = new Alerta();
        alerta.id = c.getLong(c.getColumnIndexOrThrow(ID));
        alerta.idUsuario = c.getLong(c.getColumnIndexOrThrow(ID_USUARIO));
        alerta.idMedicamento = c.getLong(c.getColumnIndexOrThrow(ID_MEDICAMENTO));
        alerta.setTipo(c.getString(c.getColumnIndexOrThrow(TIPO)));
        alerta.setMensaje(c.getString(c.getColumnIndexOrThrow(MENSAJE)));
        alerta.setFechahora(c.getString(c.getColumnIndexOrThrow(FECHA_HORA)));
        alerta.setLeida(String.valueOf(c.getInt(c.getColumnIndexOrThrow(LEIDA))));
        return alerta;
    }
}
