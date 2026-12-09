package es.ies.claudiomoyano.dam2.elpastillero.db;

import android.content.ContentValues;
import android.database.sqlite.SQLiteDatabase;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

import es.ies.claudiomoyano.dam2.elpastillero.Seguridad;

/**
 * Datos de demostración que se insertan la primera vez que se crea la base de
 * datos. Permiten probar la aplicación sin tener que darla de alta a mano.
 */
final class DatosIniciales {

    private DatosIniciales() {
    }

    static void sembrar(SQLiteDatabase db) {
        long idSergio = insertarUsuario(db,
                "Sergio Manzanera", "12345678Z", "Calle Mayor 1", "Zamora",
                "49001", "Zamora", "1980-05-12", "600111222",
                "sergio@pastillero.es", "1234", "SI", "SI");

        insertarUsuario(db,
                "Ana López", "87654321X", "Avenida de la Paz 8", "Salamanca",
                "37001", "Salamanca", "1985-09-23", "600333444",
                "ana@pastillero.es", "1234", "NO", "SI");

        insertarContacto(db, idSergio, "María Manzanera", "600555666",
                "maria@correo.es", 1);

        long idParacetamol = insertarMedicamento(db, idSergio,
                "Paracetamol", "Paracetamol", "1 comprimido cada 8 h",
                1, 24, 6, 8, "pastilla", "Comprimidos", 1, 4, "activo",
                "Tomar con agua, después de las comidas", ahora(), 1);

        long idIbuprofeno = insertarMedicamento(db, idSergio,
                "Ibuprofeno", "Ibuprofeno", "1 comprimido cada 12 h",
                1, 14, 5, 12, "pastilla", "Comprimidos", 1, 3, "activo",
                "No tomar en ayunas", ahora(), 1);

        long idOmeprazol = insertarMedicamento(db, idSergio,
                "Omeprazol", "Omeprazol", "1 cápsula en ayunas",
                1, 30, 10, 24, "pastilla", "Cápsulas", 0, 5, "activo",
                "30 minutos antes del desayuno", ahora(), 1);

        long idMetformina = insertarMedicamento(db, idSergio,
                "Metformina", "Metformina", "1 comprimido con la comida",
                1, 8, 10, 24, "pastilla", "Comprimidos", 0, 4, "activo",
                "Revisar stock: queda poco", ahora(), 1);

        insertarMedicamento(db, idSergio,
                "Jarabe para la tos", "Dextrometorfano", "10 ml cada 8 h",
                10, 40, 20, 8, "jarabe", "Jarabe", 0, 3, "pausado",
                "Solo si hay tos", ahora(), 0);

        insertarMedicamento(db, idSergio,
                "Vitamina D", "Colecalciferol", "1 gota al día",
                1, 20, 5, 24, "inyeccion", "Ampolla", 0, 5, "activo",
                "Una ampolla al mes", ahora(), 0);

        long horarioParacetamol = insertarHorario(db, idParacetamol,
                "08:00", "1 comprimido", "L,M,X,J,V,S,D", 1);
        insertarHorario(db, idParacetamol, "16:00", "1 comprimido",
                "L,M,X,J,V,S,D", 1);
        insertarHorario(db, idParacetamol, "00:00", "1 comprimido",
                "L,M,X,J,V,S,D", 1);

        long horarioIbuprofeno = insertarHorario(db, idIbuprofeno,
                "09:00", "1 comprimido", "L,M,X,J,V,S,D", 1);
        insertarHorario(db, idIbuprofeno, "21:00", "1 comprimido",
                "L,M,X,J,V,S,D", 1);

        insertarHorario(db, idOmeprazol, "07:30", "1 cápsula",
                "L,M,X,J,V,S,D", 1);
        insertarHorario(db, idMetformina, "14:00", "1 comprimido",
                "L,M,X,J,V,S,D", 1);

        String hoy = fecha(0);
        insertarToma(db, horarioParacetamol, hoy, "08:00", "08:05", "TOMADA",
                "Toma de la mañana");
        insertarToma(db, horarioParacetamol, hoy, "16:00", null, "PENDIENTE",
                "Toma de la tarde");
        insertarToma(db, horarioIbuprofeno, hoy, "09:00", null, "PENDIENTE",
                "Tomar después del desayuno");

        insertarAlerta(db, idSergio, idMetformina, "STOCK",
                "Quedan pocas unidades de Metformina", ahora(), 0);

        insertarCita(db, idSergio, fecha(1), "10:00", "Centro de Salud",
                "Medicina general", "Dra. Pérez", "Revisión anual",
                "Llevar los análisis", "PENDIENTE");

        insertarCita(db, idSergio, fecha(10), "11:30", "Hospital Virgen de la Concha",
                "Cardiología", "Dr. Gómez", "Revisión",
                "Llevar el informe de la última prueba", "PENDIENTE");
    }

    private static long insertarUsuario(SQLiteDatabase db, String nombre, String dni,
                                        String domicilio, String localidad,
                                        String codigoPostal, String provincia,
                                        String fechaNacimiento, String telefono,
                                        String email, String password,
                                        String logado, String activo) {
        ContentValues valores = new ContentValues();
        valores.put(UsuarioContact.UsuarioEntry.COLUMN_NOMBRE, nombre);
        valores.put(UsuarioContact.UsuarioEntry.COLUMN_DNI, dni);
        valores.put(UsuarioContact.UsuarioEntry.COLUMN_DOMICILIO, domicilio);
        valores.put(UsuarioContact.UsuarioEntry.COLUMN_LOCALIDAD, localidad);
        valores.put(UsuarioContact.UsuarioEntry.COLUMN_CODIGOPOSTAL, codigoPostal);
        valores.put(UsuarioContact.UsuarioEntry.COLUMN_PROVINCIA, provincia);
        valores.put(UsuarioContact.UsuarioEntry.COLUMN_FECHANACIMIENTO, fechaNacimiento);
        valores.put(UsuarioContact.UsuarioEntry.COLUMN_TELEFONO, telefono);
        valores.put(UsuarioContact.UsuarioEntry.COLUMN_EMAIL, email);
        valores.put(UsuarioContact.UsuarioEntry.COLUMN_PASSWORD, Seguridad.sha256(password));
        valores.put(UsuarioContact.UsuarioEntry.COLUMN_LOGADO, logado);
        valores.put(UsuarioContact.UsuarioEntry.COLUMN_ACTIVO, activo);
        return db.insert(UsuarioContact.UsuarioEntry.TABLE_NAME, null, valores);
    }

    private static long insertarContacto(SQLiteDatabase db, long idUsuario,
                                         String nombre, String telefono,
                                         String email, int recibeAlertas) {
        ContentValues valores = new ContentValues();
        valores.put(ContactoContact.ContactoEntry.COLUMN_idusuario, idUsuario);
        valores.put(ContactoContact.ContactoEntry.COLUMN_nombre, nombre);
        valores.put(ContactoContact.ContactoEntry.COLUMN_telefono, telefono);
        valores.put(ContactoContact.ContactoEntry.COLUMN_email, email);
        valores.put(ContactoContact.ContactoEntry.COLUMN_alertas, recibeAlertas);
        return db.insert(ContactoContact.ContactoEntry.TABLE_NAME, null, valores);
    }

    private static long insertarMedicamento(SQLiteDatabase db, long idUsuario,
                                            String nombre, String principio,
                                            String dosis, int unidades,
                                            int stock, int stockMinimo,
                                            int frecuencia, String tipo,
                                            String presentacion, int favorito,
                                            int valoracion, String estado,
                                            String notas, long fechaInicio,
                                            int recordatorio) {
        ContentValues valores = new ContentValues();
        valores.put(MedicamentoContract.MedicamentoEntry.COLUMN_idusuario, idUsuario);
        valores.put(MedicamentoContract.MedicamentoEntry.COLUMN_nombre, nombre);
        valores.put(MedicamentoContract.MedicamentoEntry.COLUMN_principioActivo, principio);
        valores.put(MedicamentoContract.MedicamentoEntry.COLUMN_dosis, dosis);
        valores.put(MedicamentoContract.MedicamentoEntry.COLUMN_unidadesToma, unidades);
        valores.put(MedicamentoContract.MedicamentoEntry.COLUMN_stock, stock);
        valores.put(MedicamentoContract.MedicamentoEntry.COLUMN_stockMinimo, stockMinimo);
        valores.put(MedicamentoContract.MedicamentoEntry.COLUMN_frecuenciaHoras, frecuencia);
        valores.put(MedicamentoContract.MedicamentoEntry.COLUMN_tipo, tipo);
        valores.put(MedicamentoContract.MedicamentoEntry.COLUMN_presentacion, presentacion);
        valores.put(MedicamentoContract.MedicamentoEntry.COLUMN_favorito, favorito);
        valores.put(MedicamentoContract.MedicamentoEntry.COLUMN_valoracion, valoracion);
        valores.put(MedicamentoContract.MedicamentoEntry.COLUMN_estado, estado);
        valores.put(MedicamentoContract.MedicamentoEntry.COLUMN_notas, notas);
        valores.put(MedicamentoContract.MedicamentoEntry.COLUMN_fechainicio, fechaInicio);
        valores.put(MedicamentoContract.MedicamentoEntry.COLUMN_recordatorio, recordatorio);
        valores.put(MedicamentoContract.MedicamentoEntry.COLUMN_creado, fechaInicio);
        return db.insert(MedicamentoContract.MedicamentoEntry.TABLE_NAME, null, valores);
    }

    private static long insertarHorario(SQLiteDatabase db, long idMedicamento,
                                        String hora, String dosis,
                                        String diasSemana, int activo) {
        ContentValues valores = new ContentValues();
        valores.put(HorarioContract.HorarioEntry.COLUMN_idmedicamento, idMedicamento);
        valores.put(HorarioContract.HorarioEntry.COLUMN_fecha, fecha(0));
        valores.put(HorarioContract.HorarioEntry.COLUMN_hora, hora);
        valores.put(HorarioContract.HorarioEntry.COLUMN_dosis, dosis);
        valores.put(HorarioContract.HorarioEntry.COLUMN_diasSemana, diasSemana);
        valores.put(HorarioContract.HorarioEntry.COLUMN_activo, activo);
        return db.insert(HorarioContract.HorarioEntry.TABLE_NAME, null, valores);
    }

    private static long insertarToma(SQLiteDatabase db, long idHorario,
                                     String fecha, String horaPrevista,
                                     String horaReal, String estado,
                                     String observaciones) {
        ContentValues valores = new ContentValues();
        valores.put(TomaContract.TomaEntry.COLUMN_idhorario, idHorario);
        valores.put(TomaContract.TomaEntry.COLUMN_fecha, fecha);
        valores.put(TomaContract.TomaEntry.COLUMN_horaprevista, horaPrevista);
        if (horaReal == null) {
            valores.putNull(TomaContract.TomaEntry.COLUMN_horareal);
        } else {
            valores.put(TomaContract.TomaEntry.COLUMN_horareal, horaReal);
        }
        valores.put(TomaContract.TomaEntry.COLUMN_estado, estado);
        valores.put(TomaContract.TomaEntry.COLUMN_observaciones, observaciones);
        return db.insert(TomaContract.TomaEntry.TABLE_NAME, null, valores);
    }

    private static long insertarAlerta(SQLiteDatabase db, long idUsuario,
                                       long idMedicamento, String tipo,
                                       String mensaje, long fechaHora,
                                       int leida) {
        ContentValues valores = new ContentValues();
        valores.put(AlertaContract.AlertaEntry.COLUMN_idusuario, idUsuario);
        valores.put(AlertaContract.AlertaEntry.COLUMN_idmedicamento, idMedicamento);
        valores.put(AlertaContract.AlertaEntry.COLUMN_tipo, tipo);
        valores.put(AlertaContract.AlertaEntry.COLUMN_mensaje, mensaje);
        valores.put(AlertaContract.AlertaEntry.COLUMN_fechahora,
                new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
                        .format(new java.util.Date(fechaHora)));
        valores.put(AlertaContract.AlertaEntry.COLUMN_leida, leida);
        return db.insert(AlertaContract.AlertaEntry.TABLE_NAME, null, valores);
    }

    private static long insertarCita(SQLiteDatabase db, long idUsuario,
                                     String fecha, String hora, String lugar,
                                     String especialista, String nombreMedico,
                                     String motivo, String observaciones,
                                     String estado) {
        ContentValues valores = new ContentValues();
        valores.put(CitaMedicaContract.CitaMedicaEntry.COLUMN_idusuario, idUsuario);
        valores.put(CitaMedicaContract.CitaMedicaEntry.COLUMN_fecha, fecha);
        valores.put(CitaMedicaContract.CitaMedicaEntry.COLUMN_hora, hora);
        valores.put(CitaMedicaContract.CitaMedicaEntry.COLUMN_lugar, lugar);
        valores.put(CitaMedicaContract.CitaMedicaEntry.COLUMN_especialista, especialista);
        valores.put(CitaMedicaContract.CitaMedicaEntry.COLUMN_nombremedico, nombreMedico);
        valores.put(CitaMedicaContract.CitaMedicaEntry.COLUMN_motivo, motivo);
        valores.put(CitaMedicaContract.CitaMedicaEntry.COLUMN_observaciones, observaciones);
        valores.put(CitaMedicaContract.CitaMedicaEntry.COLUMN_estado, estado);
        return db.insert(CitaMedicaContract.CitaMedicaEntry.TABLE_NAME, null, valores);
    }

    private static long ahora() {
        return System.currentTimeMillis();
    }

    /** Fecha con formato yyyy-MM-dd, desplazada los días indicados. */
    private static String fecha(int dias) {
        Calendar calendario = Calendar.getInstance();
        calendario.add(Calendar.DAY_OF_MONTH, dias);
        return new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                .format(calendario.getTime());
    }
}
