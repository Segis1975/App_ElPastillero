package es.ies.claudiomoyano.dam2.elpastillero.db;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import androidx.annotation.NonNull;

/**
 * Base de datos SQLite única de El Pastillero.
 *
 * <p>Agrupa todas las tablas del proyecto: usuarios, contactos, medicamentos,
 * horarios, tomas, alertas y citas médicas. Las claves ajenas se activan en
 * {@link #onConfigure(SQLiteDatabase)} y todas las relaciones usan
 * {@code ON DELETE CASCADE} para que al borrar un usuario o un medicamento no
 * queden registros huérfanos.</p>
 *
 * <p>La primera vez que se abre la aplicación se insertan datos de ejemplo
 * (dos usuarios, seis medicamentos, horarios, tomas, una alerta y dos citas)
 * desde {@link DatosIniciales}.</p>
 */
public class BaseDatos extends SQLiteOpenHelper {

    public static final String DB_NAME = "ElPastillero.db";
    public static final int DB_VERSION = 3;

    public BaseDatos(Context context) {
        super(context.getApplicationContext(), DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onConfigure(@NonNull SQLiteDatabase db) {
        super.onConfigure(db);
        // SQLite ignora las claves ajenas salvo que se activen expresamente.
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(@NonNull SQLiteDatabase db) {
        crearUsuario(db);
        crearContacto(db);
        crearMedicamento(db);
        crearHorario(db);
        crearToma(db);
        crearAlerta(db);
        crearCitaMedica(db);

        DatosIniciales.sembrar(db);
    }

    private void crearUsuario(SQLiteDatabase db) {
        db.execSQL(
                "CREATE TABLE " + UsuarioContact.UsuarioEntry.TABLE_NAME + " (" +
                        UsuarioContact.UsuarioEntry.COLUMN_IDUSUARIO + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        UsuarioContact.UsuarioEntry.COLUMN_NOMBRE + " TEXT NOT NULL, " +
                        UsuarioContact.UsuarioEntry.COLUMN_DNI + " TEXT UNIQUE, " +
                        UsuarioContact.UsuarioEntry.COLUMN_DOMICILIO + " TEXT, " +
                        UsuarioContact.UsuarioEntry.COLUMN_LOCALIDAD + " TEXT, " +
                        UsuarioContact.UsuarioEntry.COLUMN_CODIGOPOSTAL + " TEXT, " +
                        UsuarioContact.UsuarioEntry.COLUMN_PROVINCIA + " TEXT, " +
                        UsuarioContact.UsuarioEntry.COLUMN_FECHANACIMIENTO + " TEXT, " +
                        UsuarioContact.UsuarioEntry.COLUMN_TELEFONO + " TEXT, " +
                        UsuarioContact.UsuarioEntry.COLUMN_EMAIL + " TEXT UNIQUE, " +
                        UsuarioContact.UsuarioEntry.COLUMN_PASSWORD + " TEXT, " +
                        UsuarioContact.UsuarioEntry.COLUMN_LOGADO + " TEXT, " +
                        UsuarioContact.UsuarioEntry.COLUMN_ACTIVO + " TEXT)");
    }

    private void crearContacto(SQLiteDatabase db) {
        db.execSQL(
                "CREATE TABLE " + ContactoContact.ContactoEntry.TABLE_NAME + " (" +
                        ContactoContact.ContactoEntry.COLUMN_idfamiliar + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        ContactoContact.ContactoEntry.COLUMN_idusuario + " INTEGER NOT NULL, " +
                        ContactoContact.ContactoEntry.COLUMN_nombre + " TEXT NOT NULL, " +
                        ContactoContact.ContactoEntry.COLUMN_telefono + " TEXT, " +
                        ContactoContact.ContactoEntry.COLUMN_email + " TEXT, " +
                        ContactoContact.ContactoEntry.COLUMN_alertas + " INTEGER DEFAULT 0, " +
                        "FOREIGN KEY (" + ContactoContact.ContactoEntry.COLUMN_idusuario +
                        ") REFERENCES " + UsuarioContact.UsuarioEntry.TABLE_NAME + "(" +
                        UsuarioContact.UsuarioEntry.COLUMN_IDUSUARIO + ") ON DELETE CASCADE)");
    }

    private void crearMedicamento(SQLiteDatabase db) {
        db.execSQL(
                "CREATE TABLE " + MedicamentoContract.MedicamentoEntry.TABLE_NAME + " (" +
                        MedicamentoContract.MedicamentoEntry.COLUMN_idmedicamento +
                        " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        MedicamentoContract.MedicamentoEntry.COLUMN_idusuario + " INTEGER NOT NULL, " +
                        MedicamentoContract.MedicamentoEntry.COLUMN_nombre + " TEXT NOT NULL, " +
                        MedicamentoContract.MedicamentoEntry.COLUMN_principioActivo + " TEXT, " +
                        MedicamentoContract.MedicamentoEntry.COLUMN_dosis + " TEXT, " +
                        MedicamentoContract.MedicamentoEntry.COLUMN_unidadesToma + " INTEGER DEFAULT 1, " +
                        MedicamentoContract.MedicamentoEntry.COLUMN_stock + " INTEGER DEFAULT 0, " +
                        MedicamentoContract.MedicamentoEntry.COLUMN_stockMinimo + " INTEGER DEFAULT 0, " +
                        MedicamentoContract.MedicamentoEntry.COLUMN_frecuenciaHoras + " INTEGER DEFAULT 8, " +
                        MedicamentoContract.MedicamentoEntry.COLUMN_tipo + " TEXT, " +
                        MedicamentoContract.MedicamentoEntry.COLUMN_presentacion + " TEXT, " +
                        MedicamentoContract.MedicamentoEntry.COLUMN_favorito + " INTEGER DEFAULT 0, " +
                        MedicamentoContract.MedicamentoEntry.COLUMN_valoracion + " INTEGER DEFAULT 0, " +
                        MedicamentoContract.MedicamentoEntry.COLUMN_estado + " TEXT DEFAULT 'activo', " +
                        MedicamentoContract.MedicamentoEntry.COLUMN_notas + " TEXT, " +
                        MedicamentoContract.MedicamentoEntry.COLUMN_fechainicio + " INTEGER, " +
                        MedicamentoContract.MedicamentoEntry.COLUMN_recordatorio + " INTEGER DEFAULT 0, " +
                        MedicamentoContract.MedicamentoEntry.COLUMN_creado + " INTEGER, " +
                        "FOREIGN KEY (" + MedicamentoContract.MedicamentoEntry.COLUMN_idusuario +
                        ") REFERENCES " + UsuarioContact.UsuarioEntry.TABLE_NAME + "(" +
                        UsuarioContact.UsuarioEntry.COLUMN_IDUSUARIO + ") ON DELETE CASCADE)");
    }

    private void crearHorario(SQLiteDatabase db) {
        db.execSQL(
                "CREATE TABLE " + HorarioContract.HorarioEntry.TABLE_NAME + " (" +
                        HorarioContract.HorarioEntry.COLUMN_idhorario + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        HorarioContract.HorarioEntry.COLUMN_idmedicamento + " INTEGER NOT NULL, " +
                        HorarioContract.HorarioEntry.COLUMN_fecha + " TEXT, " +
                        HorarioContract.HorarioEntry.COLUMN_hora + " TEXT NOT NULL, " +
                        HorarioContract.HorarioEntry.COLUMN_dosis + " TEXT, " +
                        HorarioContract.HorarioEntry.COLUMN_diasSemana + " TEXT, " +
                        HorarioContract.HorarioEntry.COLUMN_activo + " INTEGER DEFAULT 1, " +
                        "FOREIGN KEY (" + HorarioContract.HorarioEntry.COLUMN_idmedicamento +
                        ") REFERENCES " + MedicamentoContract.MedicamentoEntry.TABLE_NAME + "(" +
                        MedicamentoContract.MedicamentoEntry.COLUMN_idmedicamento +
                        ") ON DELETE CASCADE)");
    }

    private void crearToma(SQLiteDatabase db) {
        db.execSQL(
                "CREATE TABLE " + TomaContract.TomaEntry.TABLE_NAME + " (" +
                        TomaContract.TomaEntry.COLUMN_idtoma + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        TomaContract.TomaEntry.COLUMN_idhorario + " INTEGER NOT NULL, " +
                        TomaContract.TomaEntry.COLUMN_fecha + " TEXT NOT NULL, " +
                        TomaContract.TomaEntry.COLUMN_horaprevista + " TEXT, " +
                        TomaContract.TomaEntry.COLUMN_horareal + " TEXT, " +
                        TomaContract.TomaEntry.COLUMN_estado + " TEXT DEFAULT 'PENDIENTE', " +
                        TomaContract.TomaEntry.COLUMN_observaciones + " TEXT, " +
                        "FOREIGN KEY (" + TomaContract.TomaEntry.COLUMN_idhorario +
                        ") REFERENCES " + HorarioContract.HorarioEntry.TABLE_NAME + "(" +
                        HorarioContract.HorarioEntry.COLUMN_idhorario + ") ON DELETE CASCADE)");
    }

    private void crearAlerta(SQLiteDatabase db) {
        db.execSQL(
                "CREATE TABLE " + AlertaContract.AlertaEntry.TABLE_NAME + " (" +
                        AlertaContract.AlertaEntry.COLUMN_idalerta + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        AlertaContract.AlertaEntry.COLUMN_idusuario + " INTEGER NOT NULL, " +
                        AlertaContract.AlertaEntry.COLUMN_idmedicamento + " INTEGER, " +
                        AlertaContract.AlertaEntry.COLUMN_tipo + " TEXT NOT NULL, " +
                        AlertaContract.AlertaEntry.COLUMN_mensaje + " TEXT NOT NULL, " +
                        AlertaContract.AlertaEntry.COLUMN_fechahora + " TEXT NOT NULL, " +
                        AlertaContract.AlertaEntry.COLUMN_leida + " INTEGER DEFAULT 0, " +
                        "FOREIGN KEY (" + AlertaContract.AlertaEntry.COLUMN_idusuario +
                        ") REFERENCES " + UsuarioContact.UsuarioEntry.TABLE_NAME + "(" +
                        UsuarioContact.UsuarioEntry.COLUMN_IDUSUARIO + ") ON DELETE CASCADE, " +
                        "FOREIGN KEY (" + AlertaContract.AlertaEntry.COLUMN_idmedicamento +
                        ") REFERENCES " + MedicamentoContract.MedicamentoEntry.TABLE_NAME + "(" +
                        MedicamentoContract.MedicamentoEntry.COLUMN_idmedicamento +
                        ") ON DELETE CASCADE)");
    }

    private void crearCitaMedica(SQLiteDatabase db) {
        db.execSQL(
                "CREATE TABLE " + CitaMedicaContract.CitaMedicaEntry.TABLE_NAME + " (" +
                        CitaMedicaContract.CitaMedicaEntry.COLUMN_idcita + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        CitaMedicaContract.CitaMedicaEntry.COLUMN_idusuario + " INTEGER NOT NULL, " +
                        CitaMedicaContract.CitaMedicaEntry.COLUMN_fecha + " TEXT NOT NULL, " +
                        CitaMedicaContract.CitaMedicaEntry.COLUMN_hora + " TEXT NOT NULL, " +
                        CitaMedicaContract.CitaMedicaEntry.COLUMN_lugar + " TEXT, " +
                        CitaMedicaContract.CitaMedicaEntry.COLUMN_especialista + " TEXT, " +
                        CitaMedicaContract.CitaMedicaEntry.COLUMN_nombremedico + " TEXT, " +
                        CitaMedicaContract.CitaMedicaEntry.COLUMN_motivo + " TEXT, " +
                        CitaMedicaContract.CitaMedicaEntry.COLUMN_observaciones + " TEXT, " +
                        CitaMedicaContract.CitaMedicaEntry.COLUMN_estado + " TEXT DEFAULT 'PENDIENTE', " +
                        "FOREIGN KEY (" + CitaMedicaContract.CitaMedicaEntry.COLUMN_idusuario +
                        ") REFERENCES " + UsuarioContact.UsuarioEntry.TABLE_NAME + "(" +
                        UsuarioContact.UsuarioEntry.COLUMN_IDUSUARIO + ") ON DELETE CASCADE)");
    }

    /**
     * Borra las tablas en orden inverso a las dependencias y vuelve a crearlas.
     * Se ejecuta cuando cambia {@link #DB_VERSION}.
     */
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + CitaMedicaContract.CitaMedicaEntry.TABLE_NAME);
        db.execSQL("DROP TABLE IF EXISTS " + AlertaContract.AlertaEntry.TABLE_NAME);
        db.execSQL("DROP TABLE IF EXISTS " + TomaContract.TomaEntry.TABLE_NAME);
        db.execSQL("DROP TABLE IF EXISTS " + HorarioContract.HorarioEntry.TABLE_NAME);
        db.execSQL("DROP TABLE IF EXISTS " + MedicamentoContract.MedicamentoEntry.TABLE_NAME);
        db.execSQL("DROP TABLE IF EXISTS " + ContactoContact.ContactoEntry.TABLE_NAME);
        db.execSQL("DROP TABLE IF EXISTS " + UsuarioContact.UsuarioEntry.TABLE_NAME);
        onCreate(db);
    }
}
