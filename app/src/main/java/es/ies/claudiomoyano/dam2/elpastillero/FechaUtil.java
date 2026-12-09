package es.ies.claudiomoyano.dam2.elpastillero;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/**
 * Conversiones de fechas usadas en toda la aplicación. Internamente las fechas
 * se guardan como milisegundos para poder ordenar y comparar sin ambigüedad.
 */
public final class FechaUtil {

    private FechaUtil() {
    }

    public static String fechaHora(long millis) {
        return new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(new Date(millis));
    }

    public static String fecha(long millis) {
        return new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(new Date(millis));
    }

    public static String hora(long millis) {
        return new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date(millis));
    }

    /** Formato de fecha que se guarda en SQLite: {@code yyyy-MM-dd}. */
    public static String textoFecha(long millis) {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date(millis));
    }

    /** Formato de hora que se guarda en SQLite: {@code HH:mm}. */
    public static String textoHora(long millis) {
        return new SimpleDateFormat("HH:mm", Locale.US).format(new Date(millis));
    }

    /**
     * Convierte los textos de fecha y hora de SQLite a milisegundos. Devuelve 0
     * si alguno de los valores falta o no se puede interpretar.
     */
    public static long desdeTexto(String fecha, String hora) {
        if (fecha == null || fecha.trim().isEmpty()) {
            return 0;
        }
        String texto = fecha.trim() + " " + (hora == null || hora.trim().isEmpty()
                ? "00:00" : hora.trim());
        try {
            SimpleDateFormat formato = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US);
            formato.setLenient(false);
            Date resultado = formato.parse(texto);
            return resultado == null ? 0 : resultado.getTime();
        } catch (Exception e) {
            return 0;
        }
    }

    public static long aMillis(int anio, int mes, int dia, int hora, int minuto) {
        Calendar c = Calendar.getInstance();
        c.set(Calendar.YEAR, anio);
        c.set(Calendar.MONTH, mes);
        c.set(Calendar.DAY_OF_MONTH, dia);
        c.set(Calendar.HOUR_OF_DAY, hora);
        c.set(Calendar.MINUTE, minuto);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    public static long inicioDeHoy() {
        Calendar c = Calendar.getInstance();
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    public static long manana(int hora, int minuto) {
        Calendar c = Calendar.getInstance();
        c.add(Calendar.DAY_OF_MONTH, 1);
        c.set(Calendar.HOUR_OF_DAY, hora);
        c.set(Calendar.MINUTE, minuto);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    public static long dentroDeDias(int dias, int hora, int minuto) {
        Calendar c = Calendar.getInstance();
        c.add(Calendar.DAY_OF_MONTH, dias);
        c.set(Calendar.HOUR_OF_DAY, hora);
        c.set(Calendar.MINUTE, minuto);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }
}
