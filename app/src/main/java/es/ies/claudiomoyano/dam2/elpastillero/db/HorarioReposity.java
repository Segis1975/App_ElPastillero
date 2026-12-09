package es.ies.claudiomoyano.dam2.elpastillero.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

import es.ies.claudiomoyano.dam2.elpastillero.clases.Horario;

/**
 * Repositorio de la tabla {@code horario}: las horas habituales a las que hay
 * que tomar cada medicamento.
 */
public class HorarioReposity {

    private static final String TABLA = HorarioContract.HorarioEntry.TABLE_NAME;
    private static final String ID = HorarioContract.HorarioEntry.COLUMN_idhorario;
    private static final String ID_MEDICAMENTO =
            HorarioContract.HorarioEntry.COLUMN_idmedicamento;
    private static final String FECHA = HorarioContract.HorarioEntry.COLUMN_fecha;
    private static final String HORA = HorarioContract.HorarioEntry.COLUMN_hora;
    private static final String DOSIS = HorarioContract.HorarioEntry.COLUMN_dosis;
    private static final String DIAS = HorarioContract.HorarioEntry.COLUMN_diasSemana;
    private static final String ACTIVO = HorarioContract.HorarioEntry.COLUMN_activo;

    private final BaseDatos baseDatos;

    public HorarioReposity(Context context) {
        this.baseDatos = new BaseDatos(context.getApplicationContext());
    }

    public long insertar(long idMedicamento, Horario horario) {
        if (idMedicamento <= 0 || horario == null) {
            return -1;
        }
        SQLiteDatabase db = baseDatos.getWritableDatabase();
        ContentValues valores = valoresDe(horario);
        valores.put(ID_MEDICAMENTO, idMedicamento);
        return db.insert(TABLA, null, valores);
    }

    public int actualizar(Horario horario) {
        if (horario == null || horario.id <= 0) {
            return 0;
        }
        SQLiteDatabase db = baseDatos.getWritableDatabase();
        return db.update(TABLA, valoresDe(horario), ID + " = ?",
                new String[]{String.valueOf(horario.id)});
    }

    public int borrar(long idHorario) {
        SQLiteDatabase db = baseDatos.getWritableDatabase();
        return db.delete(TABLA, ID + " = ?", new String[]{String.valueOf(idHorario)});
    }

    public List<Horario> porMedicamento(long idMedicamento) {
        SQLiteDatabase db = baseDatos.getReadableDatabase();
        List<Horario> lista = new ArrayList<>();
        try (Cursor c = db.query(TABLA, null,
                ID_MEDICAMENTO + " = ?", new String[]{String.valueOf(idMedicamento)},
                null, null, HORA + " ASC")) {
            while (c.moveToNext()) {
                lista.add(deCursor(c));
            }
        }
        return lista;
    }

    /** Busca un horario del medicamento a esa hora, o null si no existe. */
    public Horario porMedicamentoYHora(long idMedicamento, String hora) {
        SQLiteDatabase db = baseDatos.getReadableDatabase();
        try (Cursor c = db.query(TABLA, null,
                ID_MEDICAMENTO + " = ? AND " + HORA + " = ?",
                new String[]{String.valueOf(idMedicamento), hora},
                null, null, null, "1")) {
            return c.moveToFirst() ? deCursor(c) : null;
        }
    }

    private Horario deCursor(Cursor c) {
        Horario horario = new Horario();
        horario.id = c.getLong(c.getColumnIndexOrThrow(ID));
        horario.idMedicamento = c.getLong(c.getColumnIndexOrThrow(ID_MEDICAMENTO));
        horario.setFecha(c.getString(c.getColumnIndexOrThrow(FECHA)));
        horario.setHora(c.getString(c.getColumnIndexOrThrow(HORA)));
        horario.setDosis(c.getString(c.getColumnIndexOrThrow(DOSIS)));
        horario.setDiasSemana(c.getString(c.getColumnIndexOrThrow(DIAS)));
        horario.setActivo(String.valueOf(c.getInt(c.getColumnIndexOrThrow(ACTIVO))));
        return horario;
    }

    private ContentValues valoresDe(Horario horario) {
        ContentValues valores = new ContentValues();
        valores.put(FECHA, horario.getFecha());
        valores.put(HORA, horario.getHora());
        valores.put(DOSIS, horario.getDosis());
        valores.put(DIAS, horario.getDiasSemana());
        valores.put(ACTIVO, "0".equals(horario.getActivo()) ? 0 : 1);
        return valores;
    }
}
