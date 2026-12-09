package es.ies.claudiomoyano.dam2.elpastillero.db;

import android.provider.BaseColumns;

/**
 * Contrato de la tabla {@code usuario}.
 * Cada constante se usa también al crear la tabla en {@link BaseDatos}.
 */
public final class UsuarioContact {

    private UsuarioContact() {
    }

    public static class UsuarioEntry implements BaseColumns {
        public static final String TABLE_NAME = "usuario";
        public static final String COLUMN_IDUSUARIO = "idusuario";
        public static final String COLUMN_NOMBRE = "nombre";
        public static final String COLUMN_DNI = "dni";
        public static final String COLUMN_DOMICILIO = "domicilio";
        public static final String COLUMN_LOCALIDAD = "localidad";
        public static final String COLUMN_CODIGOPOSTAL = "codigopostal";
        public static final String COLUMN_PROVINCIA = "provincia";
        public static final String COLUMN_FECHANACIMIENTO = "fecha_nacimiento";
        public static final String COLUMN_TELEFONO = "telefono";
        public static final String COLUMN_EMAIL = "email";
        public static final String COLUMN_PASSWORD = "password";
        public static final String COLUMN_LOGADO = "logado";
        public static final String COLUMN_ACTIVO = "activo";
    }
}
