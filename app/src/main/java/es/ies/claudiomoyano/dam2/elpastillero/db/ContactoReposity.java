package es.ies.claudiomoyano.dam2.elpastillero.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

import es.ies.claudiomoyano.dam2.elpastillero.clases.Contacto;

/**
 * Repositorio de la tabla {@code contacto}: familiar o persona de confianza
 * que recibe los avisos del usuario.
 */
public class ContactoReposity {

    private static final String TABLA = ContactoContact.ContactoEntry.TABLE_NAME;
    private static final String ID = ContactoContact.ContactoEntry.COLUMN_idfamiliar;
    private static final String ID_USUARIO = ContactoContact.ContactoEntry.COLUMN_idusuario;
    private static final String NOMBRE = ContactoContact.ContactoEntry.COLUMN_nombre;
    private static final String TELEFONO = ContactoContact.ContactoEntry.COLUMN_telefono;
    private static final String EMAIL = ContactoContact.ContactoEntry.COLUMN_email;
    private static final String ALERTAS = ContactoContact.ContactoEntry.COLUMN_alertas;

    private final BaseDatos baseDatos;

    public ContactoReposity(Context context) {
        this.baseDatos = new BaseDatos(context.getApplicationContext());
    }

    public long insertarContacto(long idUsuario, Contacto c) {
        return insertar(idUsuario, c);
    }

    public long insertar(long idUsuario, Contacto c) {
        if (idUsuario <= 0 || c == null) {
            return -1;
        }
        SQLiteDatabase db = baseDatos.getWritableDatabase();

        ContentValues valores = valoresDe(c);
        valores.put(ID_USUARIO, idUsuario);
        return db.insert(TABLA, null, valores);
    }

    /** Devuelve el primer contacto del usuario o null si todavía no tiene. */
    public Contacto buscarContacto(long idUsuario) {
        SQLiteDatabase db = baseDatos.getReadableDatabase();
        try (Cursor cursor = db.query(TABLA, null,
                ID_USUARIO + " = ?", new String[]{String.valueOf(idUsuario)},
                null, null, ID + " ASC", "1")) {
            return cursor.moveToFirst() ? deCursor(cursor) : null;
        }
    }

    public List<Contacto> todos(long idUsuario) {
        SQLiteDatabase db = baseDatos.getReadableDatabase();
        List<Contacto> lista = new ArrayList<>();
        try (Cursor cursor = db.query(TABLA, null,
                ID_USUARIO + " = ?", new String[]{String.valueOf(idUsuario)},
                null, null, NOMBRE + " COLLATE NOCASE")) {
            while (cursor.moveToNext()) {
                lista.add(deCursor(cursor));
            }
        }
        return lista;
    }

    public int modificarContacto(long idUsuario, Contacto c) {
        return modificar(idUsuario, c);
    }

    public int modificar(long idUsuario, Contacto c) {
        if (idUsuario <= 0 || c == null) {
            return 0;
        }
        SQLiteDatabase db = baseDatos.getWritableDatabase();
        return db.update(TABLA, valoresDe(c), ID_USUARIO + " = ?",
                new String[]{String.valueOf(idUsuario)});
    }

    public int borrar(long idUsuario) {
        SQLiteDatabase db = baseDatos.getWritableDatabase();
        return db.delete(TABLA, ID_USUARIO + " = ?",
                new String[]{String.valueOf(idUsuario)});
    }

    private Contacto deCursor(Cursor cursor) {
        Contacto contacto = new Contacto();
        contacto.setNombre(cursor.getString(cursor.getColumnIndexOrThrow(NOMBRE)));
        contacto.setTelefono(cursor.getString(cursor.getColumnIndexOrThrow(TELEFONO)));
        contacto.setEmail(cursor.getString(cursor.getColumnIndexOrThrow(EMAIL)));
        contacto.setRecibeAlertas(cursor.getInt(cursor.getColumnIndexOrThrow(ALERTAS)));
        return contacto;
    }

    private ContentValues valoresDe(Contacto c) {
        ContentValues valores = new ContentValues();
        valores.put(NOMBRE, c.getNombre());
        valores.put(TELEFONO, c.getTelefono());
        valores.put(EMAIL, c.getEmail());
        valores.put(ALERTAS, c.getRecibeAlertas());
        return valores;
    }
}

