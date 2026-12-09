package es.ies.claudiomoyano.dam2.elpastillero.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

import es.ies.claudiomoyano.dam2.elpastillero.Seguridad;
import es.ies.claudiomoyano.dam2.elpastillero.clases.Usuario;

/**
 * Acceso a la tabla {@code usuario}. Las contraseñas se guardan y se comparan
 * con SHA-256, nunca en claro.
 */
public class UsuarioReposity {

    private static final String TABLA = UsuarioContact.UsuarioEntry.TABLE_NAME;
    private static final String ID = UsuarioContact.UsuarioEntry.COLUMN_IDUSUARIO;
    private static final String NOMBRE = UsuarioContact.UsuarioEntry.COLUMN_NOMBRE;
    private static final String DNI = UsuarioContact.UsuarioEntry.COLUMN_DNI;
    private static final String DOMICILIO = UsuarioContact.UsuarioEntry.COLUMN_DOMICILIO;
    private static final String LOCALIDAD = UsuarioContact.UsuarioEntry.COLUMN_LOCALIDAD;
    private static final String CODIGOPOSTAL = UsuarioContact.UsuarioEntry.COLUMN_CODIGOPOSTAL;
    private static final String PROVINCIA = UsuarioContact.UsuarioEntry.COLUMN_PROVINCIA;
    private static final String FECHANACIMIENTO = UsuarioContact.UsuarioEntry.COLUMN_FECHANACIMIENTO;
    private static final String TELEFONO = UsuarioContact.UsuarioEntry.COLUMN_TELEFONO;
    private static final String EMAIL = UsuarioContact.UsuarioEntry.COLUMN_EMAIL;
    private static final String PASSWORD = UsuarioContact.UsuarioEntry.COLUMN_PASSWORD;
    private static final String LOGADO = UsuarioContact.UsuarioEntry.COLUMN_LOGADO;
    private static final String ACTIVO = UsuarioContact.UsuarioEntry.COLUMN_ACTIVO;

    private final BaseDatos baseDatos;

    public UsuarioReposity(Context context) {
        this.baseDatos = new BaseDatos(context.getApplicationContext());
    }

    /** Inserta un usuario nuevo. Devuelve el id generado o -1 si falla. */
    public long insertar(Usuario usuario) {
        if (usuario == null || usuario.getEmail() == null || usuario.getEmail().trim().isEmpty()) {
            return -1;
        }

        SQLiteDatabase db = baseDatos.getWritableDatabase();
        ContentValues valores = new ContentValues();
        valores.put(NOMBRE, usuario.getNombre());
        valores.put(DNI, usuario.getDNI());
        valores.put(DOMICILIO, usuario.getDomicilio());
        valores.put(LOCALIDAD, usuario.getLocalidad());
        valores.put(CODIGOPOSTAL, usuario.getCodigopostal());
        valores.put(PROVINCIA, usuario.getProvincia());
        valores.put(FECHANACIMIENTO, usuario.getFechanacimiento());
        valores.put(TELEFONO, usuario.getTelefono());
        valores.put(EMAIL, usuario.getEmail().trim());
        valores.put(PASSWORD, Seguridad.sha256(usuario.getPassword() == null
                ? "" : usuario.getPassword()));
        valores.put(LOGADO, "NO");
        valores.put(ACTIVO, "SI");

        try {
            return db.insert(TABLA, null, valores);
        } catch (Exception e) {
            return -1;
        }
    }

    /** Devuelve el id del usuario si el correo y la contraseña coinciden. */
    public int buscarEntrada(String email, String password) {
        SQLiteDatabase db = baseDatos.getReadableDatabase();
        String sql = "SELECT " + ID + " FROM " + TABLA +
                " WHERE " + EMAIL + " = ? AND " + PASSWORD + " = ? LIMIT 1";

        try (Cursor cursor = db.rawQuery(sql,
                new String[]{email == null ? "" : email.trim(),
                        Seguridad.sha256(password == null ? "" : password)})) {
            return cursor.moveToFirst() ? cursor.getInt(0) : -1;
        }
    }

    public String buscarnombre(int idUsuario) {
        SQLiteDatabase db = baseDatos.getReadableDatabase();
        String sql = "SELECT " + NOMBRE + " FROM " + TABLA +
                " WHERE " + ID + " = ?";
        try (Cursor cursor = db.rawQuery(sql,
                new String[]{String.valueOf(idUsuario)})) {
            return cursor.moveToFirst() ? cursor.getString(0) : "";
        }
    }

    public String nombre(String email, String password) {
        SQLiteDatabase db = baseDatos.getReadableDatabase();
        String sql = "SELECT " + NOMBRE + " FROM " + TABLA +
                " WHERE " + EMAIL + " = ? AND " + PASSWORD + " = ? LIMIT 1";
        try (Cursor cursor = db.rawQuery(sql,
                new String[]{email == null ? "" : email.trim(),
                        Seguridad.sha256(password == null ? "" : password)})) {
            return cursor.moveToFirst() ? cursor.getString(0) : null;
        }
    }

    /**
     * Marca el usuario como conectado y desmarca al resto. Se usa cuando el
     * usuario pulsa "Recordarme".
     */
    public int ponerLogado(String email, String password) {
        SQLiteDatabase db = baseDatos.getWritableDatabase();
        ContentValues apagado = new ContentValues();
        apagado.put(LOGADO, "NO");
        db.update(TABLA, apagado, null, null);

        ContentValues encendido = new ContentValues();
        encendido.put(LOGADO, "SI");
        return db.update(TABLA, encendido,
                EMAIL + " = ? AND " + PASSWORD + " = ?",
                new String[]{email == null ? "" : email.trim(),
                        Seguridad.sha256(password == null ? "" : password)});
    }

    /** Devuelve el usuario completo o uno vacío si no existe. */
    public Usuario buscarUsuario(long idUsuario) {
        SQLiteDatabase db = baseDatos.getReadableDatabase();
        String sql = "SELECT " + ID + ", " + NOMBRE + ", " + DNI + ", " + DOMICILIO +
                ", " + LOCALIDAD + ", " + CODIGOPOSTAL + ", " + PROVINCIA + ", " +
                FECHANACIMIENTO + ", " + TELEFONO + ", " + EMAIL +
                " FROM " + TABLA + " WHERE " + ID + " = ?";

        Usuario usuario = new Usuario();
        try (Cursor cursor = db.rawQuery(sql, new String[]{String.valueOf(idUsuario)})) {
            if (cursor.moveToFirst()) {
                usuario.setId(cursor.getLong(0));
                usuario.setNombre(cursor.getString(1));
                usuario.setDNI(cursor.getString(2));
                usuario.setDomicilio(cursor.getString(3));
                usuario.setLocalidad(cursor.getString(4));
                usuario.setCodigopostal(cursor.getString(5));
                usuario.setProvincia(cursor.getString(6));
                usuario.setFechanacimiento(cursor.getString(7));
                usuario.setTelefono(cursor.getString(8));
                usuario.setEmail(cursor.getString(9));
            }
        }
        return usuario;
    }

    /** Devuelve el primer usuario con ese correo, o null. */
    public Usuario buscarPorEmail(String email) {
        SQLiteDatabase db = baseDatos.getReadableDatabase();
        String sql = "SELECT " + ID + ", " + NOMBRE + ", " + EMAIL +
                " FROM " + TABLA + " WHERE " + EMAIL + " = ? LIMIT 1";
        try (Cursor cursor = db.rawQuery(sql,
                new String[]{email == null ? "" : email.trim()})) {
            if (cursor.moveToFirst()) {
                Usuario usuario = new Usuario();
                usuario.setId(cursor.getLong(0));
                usuario.setNombre(cursor.getString(1));
                usuario.setEmail(cursor.getString(2));
                return usuario;
            }
        }
        return null;
    }

    public boolean existeEmail(String email) {
        return buscarPorEmail(email) != null;
    }

    public boolean emailEnUso(String email, long idUsuario) {
        SQLiteDatabase db = baseDatos.getReadableDatabase();
        String sql = "SELECT COUNT(*) FROM " + TABLA +
                " WHERE " + EMAIL + " = ? AND " + ID + " <> ?";
        try (Cursor cursor = db.rawQuery(sql,
                new String[]{email == null ? "" : email.trim(),
                        String.valueOf(idUsuario)})) {
            return cursor.moveToFirst() && cursor.getInt(0) > 0;
        }
    }

    public boolean actualizarUsuario(long idUsuario, Usuario usuario) {
        SQLiteDatabase db = baseDatos.getWritableDatabase();
        ContentValues valores = new ContentValues();
        valores.put(NOMBRE, usuario.getNombre());
        valores.put(DNI, usuario.getDNI());
        valores.put(DOMICILIO, usuario.getDomicilio());
        valores.put(LOCALIDAD, usuario.getLocalidad());
        valores.put(CODIGOPOSTAL, usuario.getCodigopostal());
        valores.put(PROVINCIA, usuario.getProvincia());
        valores.put(FECHANACIMIENTO, usuario.getFechanacimiento());
        valores.put(TELEFONO, usuario.getTelefono());
        valores.put(EMAIL, usuario.getEmail());

        try {
            return db.update(TABLA, valores, ID + " = ?",
                    new String[]{String.valueOf(idUsuario)}) > 0;
        } catch (Exception e) {
            return false;
        }
    }

    /** Actualiza solo nombre y correo desde la pantalla de perfil. */
    public int actualizarPerfil(long idUsuario, String nombre, String email) {
        SQLiteDatabase db = baseDatos.getWritableDatabase();
        ContentValues valores = new ContentValues();
        valores.put(NOMBRE, nombre);
        valores.put(EMAIL, email);
        return db.update(TABLA, valores, ID + " = ?",
                new String[]{String.valueOf(idUsuario)});
    }

    public int borrarUsuario(long idUsuario) {
        SQLiteDatabase db = baseDatos.getWritableDatabase();
        return db.delete(TABLA, ID + " = ?", new String[]{String.valueOf(idUsuario)});
    }

    public List<Usuario> todos() {
        SQLiteDatabase db = baseDatos.getReadableDatabase();
        List<Usuario> lista = new ArrayList<>();
        try (Cursor cursor = db.query(TABLA, new String[]{ID, NOMBRE, EMAIL},
                null, null, null, null, NOMBRE + " COLLATE NOCASE")) {
            while (cursor.moveToNext()) {
                Usuario usuario = new Usuario();
                usuario.setId(cursor.getLong(0));
                usuario.setNombre(cursor.getString(1));
                usuario.setEmail(cursor.getString(2));
                lista.add(usuario);
            }
        }
        return lista;
    }
}
