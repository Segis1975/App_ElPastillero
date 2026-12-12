package es.ies.claudiomoyano.dam2.elpastillero.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

import es.ies.claudiomoyano.dam2.elpastillero.clases.Medicamento;

/**
 * Repositorio SQLite de medicamentos.
 * Equivale a todas las operaciones que antes estaban en MedicamentoDao (Room),
 * pero usando BaseDatos/MedicamentoContract y el modelo clases.Medicamento.
 */
public class MedicamentoReposity {

    private static final String TABLA = MedicamentoContract.MedicamentoEntry.TABLE_NAME;
    private static final String ID = MedicamentoContract.MedicamentoEntry.COLUMN_idmedicamento;
    private static final String ID_USUARIO = MedicamentoContract.MedicamentoEntry.COLUMN_idusuario;
    private static final String NOMBRE = MedicamentoContract.MedicamentoEntry.COLUMN_nombre;
    private static final String PRINCIPIO = MedicamentoContract.MedicamentoEntry.COLUMN_principioActivo;
    private static final String DOSIS = MedicamentoContract.MedicamentoEntry.COLUMN_dosis;
    private static final String UNIDADES = MedicamentoContract.MedicamentoEntry.COLUMN_unidadesToma;
    private static final String STOCK = MedicamentoContract.MedicamentoEntry.COLUMN_stock;
    private static final String STOCK_MIN = MedicamentoContract.MedicamentoEntry.COLUMN_stockMinimo;
    private static final String FRECUENCIA = MedicamentoContract.MedicamentoEntry.COLUMN_frecuenciaHoras;
    private static final String TIPO = MedicamentoContract.MedicamentoEntry.COLUMN_tipo;
    private static final String PRESENTACION = MedicamentoContract.MedicamentoEntry.COLUMN_presentacion;
    private static final String FAVORITO = MedicamentoContract.MedicamentoEntry.COLUMN_favorito;
    private static final String VALORACION = MedicamentoContract.MedicamentoEntry.COLUMN_valoracion;
    private static final String ESTADO = MedicamentoContract.MedicamentoEntry.COLUMN_estado;
    private static final String NOTAS = MedicamentoContract.MedicamentoEntry.COLUMN_notas;
    private static final String FECHA_INICIO = MedicamentoContract.MedicamentoEntry.COLUMN_fechainicio;
    private static final String RECORDATORIO = MedicamentoContract.MedicamentoEntry.COLUMN_recordatorio;
    private static final String CREADO = MedicamentoContract.MedicamentoEntry.COLUMN_creado;

    private final BaseDatos baseDatos;

    public MedicamentoReposity(Context context) {
        this.baseDatos = new BaseDatos(context.getApplicationContext());
    }
    /** SELECT * FROM medicamento ORDER BY nombre COLLATE NOCASE */
    public List<Medicamento> todos() {
        return consultarLista(null, null, NOMBRE + " COLLATE NOCASE");
    }

    /** SELECT * FROM medicamento WHERE idUsuario = ? ORDER BY nombre COLLATE NOCASE */
    public List<Medicamento> todos(long idUsuario) {
        return consultarLista(
                ID_USUARIO + " = ?",
                new String[]{String.valueOf(idUsuario)},
                NOMBRE + " COLLATE NOCASE");
    }

    /**
     * SELECT * FROM medicamento
     * WHERE nombre LIKE ? OR principioActivo LIKE ?
     *
     * El parámetro debe llevar los comodines, igual que en el DAO:
     * repositorio.buscar("%paracetamol%");
     */
    public List<Medicamento> buscar(String filtro) {
        String patron = (filtro == null) ? "%" : filtro;

        return consultarLista(
                NOMBRE + " LIKE ? OR " + PRINCIPIO + " LIKE ?",
                new String[]{patron, patron},
                NOMBRE + " COLLATE NOCASE");
    }

    /** Igual que {@link #buscar(String)} pero limitado a un usuario. */
    public List<Medicamento> buscar(long idUsuario, String filtro) {
        String patron = (filtro == null) ? "%" : filtro;

        return consultarLista(
                "(" + NOMBRE + " LIKE ? OR " + PRINCIPIO + " LIKE ?) AND " + ID_USUARIO + " = ?",
                new String[]{patron, patron, String.valueOf(idUsuario)},
                NOMBRE + " COLLATE NOCASE");
    }

    /** SELECT * FROM medicamento WHERE idMedicamento = ? */
    public Medicamento porId(long id) {
        return consultarUno(ID + " = ?", new String[]{String.valueOf(id)});
    }

    /** SELECT * FROM medicamento WHERE idMedicamento = ? AND idUsuario = ? */
    public Medicamento porId(long id, long idUsuario) {
        return consultarUno(
                ID + " = ? AND " + ID_USUARIO + " = ?",
                new String[]{String.valueOf(id), String.valueOf(idUsuario)});
    }

    /** SELECT COUNT(*) FROM medicamento */
    public int contar() {
        return consultarEntero("SELECT COUNT(*) FROM " + TABLA, null);
    }

    /** SELECT COUNT(*) FROM medicamento WHERE idUsuario = ? */
    public int contar(long idUsuario) {
        return consultarEntero(
                "SELECT COUNT(*) FROM " + TABLA + " WHERE " + ID_USUARIO + " = ?",
                new String[]{String.valueOf(idUsuario)});
    }

    /** Medicamentos marcados como favoritos (mi lista personal) de un usuario. */
    public List<Medicamento> favoritos(long idUsuario) {
        return consultarLista(
                FAVORITO + " = 1 AND " + ID_USUARIO + " = ?",
                new String[]{String.valueOf(idUsuario)},
                NOMBRE + " COLLATE NOCASE");
    }

    /** SELECT * FROM medicamento WHERE stock <= stockMinimo ORDER BY stock ASC */
    public List<Medicamento> stockBajo() {
        return consultarLista(
                STOCK + " <= " + STOCK_MIN,
                null,
                STOCK + " ASC");
    }

    /** SELECT * FROM medicamento WHERE stock <= stockMinimo AND idUsuario = ? ORDER BY stock ASC */
    public List<Medicamento> stockBajo(long idUsuario) {
        return consultarLista(
                STOCK + " <= " + STOCK_MIN + " AND " + ID_USUARIO + " = ?",
                new String[]{String.valueOf(idUsuario)},
                STOCK + " ASC");
    }

    /** SELECT IFNULL(SUM(stock), 0) FROM medicamento */
    public int stockTotal() {
        return consultarEntero("SELECT IFNULL(SUM(" + STOCK + "), 0) FROM " + TABLA, null);
    }

    /** SELECT IFNULL(SUM(stock), 0) FROM medicamento WHERE idUsuario = ? */
    public int stockTotal(long idUsuario) {
        return consultarEntero(
                "SELECT IFNULL(SUM(" + STOCK + "), 0) FROM " + TABLA +
                        " WHERE " + ID_USUARIO + " = ?",
                new String[]{String.valueOf(idUsuario)});
    }

    /** Comprueba si el medicamento indicado existe en la base de datos. */
    public boolean existe(long id) {
        return porId(id) != null;
    }

    // ============================================================
    // INSERCIÓN, ACTUALIZACIÓN Y BORRADO
    // ============================================================

    /**
     * INSERT INTO medicamento (...)
     * Necesita idUsuario porque la tabla SQLite tiene esa clave foránea.
     */
    public long insertar(long idUsuario, Medicamento medicamento) {
        if (medicamento == null || idUsuario <= 0) {
            return -1;
        }

        SQLiteDatabase db = baseDatos.getWritableDatabase();

        ContentValues valores = valoresDe(medicamento);
        valores.put(ID_USUARIO, idUsuario);

        return db.insert(TABLA, null, valores);
    }

    /** Mantiene el nombre anterior para no romper el código que ya lo usaba. */
    public long insertarMedicamento(long idUsuario, Medicamento medicamento) {

        return insertar(idUsuario, medicamento);
    }

    /** UPDATE medicamento SET ... WHERE idMedicamento = ? */
    public int actualizar(Medicamento medicamento) {
        if (medicamento == null || medicamento.id <= 0) {
            return 0;
        }

        SQLiteDatabase db = baseDatos.getWritableDatabase();

        return db.update(
                TABLA,
                valoresDe(medicamento),
                ID + " = ?",
                new String[]{String.valueOf(medicamento.id)});
    }

    /** UPDATE medicamento SET ... WHERE idMedicamento = ? AND idUsuario = ? */
    public int actualizar(long idUsuario, Medicamento medicamento) {
        if (medicamento == null || medicamento.id <= 0 || idUsuario <= 0) {
            return 0;
        }

        SQLiteDatabase db = baseDatos.getWritableDatabase();

        return db.update(
                TABLA,
                valoresDe(medicamento),
                ID + " = ? AND " + ID_USUARIO + " = ?",
                new String[]{String.valueOf(medicamento.id), String.valueOf(idUsuario)});
    }

    /** DELETE FROM medicamento WHERE idMedicamento = ? */
    public int borrar(Medicamento medicamento) {
        if (medicamento == null) {
            return 0;
        }
        return borrar(medicamento.id);
    }

    /** DELETE FROM medicamento WHERE idMedicamento = ? */
    public int borrar(long id) {
        SQLiteDatabase db = baseDatos.getWritableDatabase();

        return db.delete(
                TABLA,
                ID + " = ?",
                new String[]{String.valueOf(id)});
    }

    /** DELETE FROM medicamento WHERE idMedicamento = ? AND idUsuario = ? */
    public int borrar(long id, long idUsuario) {
        SQLiteDatabase db = baseDatos.getWritableDatabase();

        return db.delete(
                TABLA,
                ID + " = ? AND " + ID_USUARIO + " = ?",
                new String[]{String.valueOf(id), String.valueOf(idUsuario)});
    }

    // ============================================================
    // OPERACIONES DE STOCK
    // ============================================================

    /** Resta stock sin bajar nunca de cero. */
    public void descontarStock(long id, int cantidad) {
        SQLiteDatabase db = baseDatos.getWritableDatabase();

        db.execSQL(
                "UPDATE " + TABLA +
                        " SET " + STOCK + " = CASE WHEN " + STOCK +
                        " >= ? THEN " + STOCK + " - ? ELSE 0 END" +
                        " WHERE " + ID + " = ?",
                new Object[]{cantidad, cantidad, id});
    }

    /** Suma stock al medicamento indicado. */
    public void devolverStock(long id, int cantidad) {
        SQLiteDatabase db = baseDatos.getWritableDatabase();

        db.execSQL(
                "UPDATE " + TABLA +
                        " SET " + STOCK + " = " + STOCK + " + ?" +
                        " WHERE " + ID + " = ?",
                new Object[]{cantidad, id});
    }

    // ============================================================
    // MÉTODOS AUXILIARES
    // ============================================================

    /** Ejecuta una consulta que devuelve una lista de medicamentos. */
    private List<Medicamento> consultarLista(String seleccion, String[] argumentos, String orden) {
        SQLiteDatabase db = baseDatos.getReadableDatabase();
        List<Medicamento> lista = new ArrayList<>();

        try (Cursor cursor = db.query(
                TABLA,
                null,
                seleccion,
                argumentos,
                null,
                null,
                orden)) {

            while (cursor.moveToNext()) {
                lista.add(deCursor(cursor));
            }
        }

        return lista;
    }

    /** Ejecuta una consulta que devuelve un único medicamento (o null). */
    private Medicamento consultarUno(String seleccion, String[] argumentos) {
        SQLiteDatabase db = baseDatos.getReadableDatabase();

        try (Cursor cursor = db.query(
                TABLA,
                null,
                seleccion,
                argumentos,
                null,
                null,
                null,
                "1")) {

            if (cursor.moveToFirst()) {
                return deCursor(cursor);
            }
        }

        return null;
    }

    /** Ejecuta una consulta escalar (COUNT, SUM...). */
    private int consultarEntero(String sql, String[] argumentos) {
        SQLiteDatabase db = baseDatos.getReadableDatabase();

        try (Cursor cursor = db.rawQuery(sql, argumentos)) {
            return cursor.moveToFirst() ? cursor.getInt(0) : 0;
        }
    }

    /** Pasa un Medicamento a ContentValues (sin id ni idUsuario). */
    private ContentValues valoresDe(Medicamento med) {
        ContentValues valores = new ContentValues();

        valores.put(NOMBRE, med.getNombre());
        valores.put(PRINCIPIO, med.getPrincipioActivo());
        valores.put(DOSIS, med.getDosis());
        valores.put(UNIDADES, med.getUnidadesPorToma());
        valores.put(STOCK, med.getStock());
        valores.put(STOCK_MIN, med.getStockMinimo());
        valores.put(FRECUENCIA, med.getFrecuenciaHoras());
        valores.put(TIPO, med.getTipo());
        valores.put(PRESENTACION, med.getPresentacion());
        valores.put(FAVORITO, med.getFavorito());
        valores.put(VALORACION, med.getValoracion());
        valores.put(ESTADO, med.getEstado());
        valores.put(NOTAS, med.getNotas());
        valores.put(FECHA_INICIO, med.getFechaInicio());
        valores.put(RECORDATORIO, med.getRecordatorio());
        valores.put(CREADO, med.getCreado());

        return valores;
    }

    /** Convierte una fila de SQLite en un objeto Medicamento. */
    private Medicamento deCursor(Cursor c) {
        Medicamento med = new Medicamento();

        med.id = c.getLong(c.getColumnIndexOrThrow(ID));
        med.nombre = c.getString(c.getColumnIndexOrThrow(NOMBRE));
        med.principioActivo = c.getString(c.getColumnIndexOrThrow(PRINCIPIO));
        med.dosis = c.getString(c.getColumnIndexOrThrow(DOSIS));
        med.unidadesPorToma = c.getInt(c.getColumnIndexOrThrow(UNIDADES));
        med.stock = c.getInt(c.getColumnIndexOrThrow(STOCK));
        med.stockMinimo = c.getInt(c.getColumnIndexOrThrow(STOCK_MIN));
        med.frecuenciaHoras = c.getInt(c.getColumnIndexOrThrow(FRECUENCIA));
        med.tipo = c.getString(c.getColumnIndexOrThrow(TIPO));
        med.presentacion = c.getString(c.getColumnIndexOrThrow(PRESENTACION));
        med.favorito = c.getInt(c.getColumnIndexOrThrow(FAVORITO)) != 0;
        med.valoracion = c.getInt(c.getColumnIndexOrThrow(VALORACION));
        med.estado = c.getString(c.getColumnIndexOrThrow(ESTADO));
        med.notas = c.getString(c.getColumnIndexOrThrow(NOTAS));
        med.fechaInicio = c.getLong(c.getColumnIndexOrThrow(FECHA_INICIO));
        med.recordatorio = c.getInt(c.getColumnIndexOrThrow(RECORDATORIO)) != 0;
        med.creado = c.getLong(c.getColumnIndexOrThrow(CREADO));

        return med;
    }
}
