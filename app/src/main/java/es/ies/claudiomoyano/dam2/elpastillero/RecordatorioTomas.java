package es.ies.claudiomoyano.dam2.elpastillero;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import es.ies.claudiomoyano.dam2.elpastillero.clases.TomaDetalle;
import es.ies.claudiomoyano.dam2.elpastillero.db.TomaReposity;

/**
 * Programa los avisos locales de las tomas.
 *
 * <p>Por cada toma pendiente del usuario se registra una alarma que se dispara
 * {@link #MINUTOS_ANTELACION} minutos antes de la hora prevista. La alarma la
 * recoge {@link RecordatorioReceiver}, que comprueba que la toma sigue
 * pendiente y publica la notificación.</p>
 *
 * <p>Los identificadores de las alarmas activas se guardan en
 * {@code SharedPreferences} para poder cancelarlas todas al desactivar los
 * avisos, cerrar sesión o reprogramarlas cuando cambian las tomas.</p>
 */
public final class RecordatorioTomas {

    /** Canal de notificaciones que se crea en Android 8.0 y superiores. */
    public static final String CANAL_ID = "recordatorios_tomas";

    public static final String EXTRA_ID_TOMA = "extra_id_toma";
    public static final String EXTRA_MEDICAMENTO = "extra_medicamento";
    public static final String EXTRA_FECHA_HORA = "extra_fecha_hora";

    /** Minutos de antelación con los que se avisa de cada toma. */
    public static final int MINUTOS_ANTELACION = 5;

    private static final long MINUTO_MILLIS = 60L * 1000L;
    private static final long DIA_MILLIS = 24L * 60L * MINUTO_MILLIS;
    /** Solo se programan las tomas de los próximos 30 días. */
    private static final long HORIZONTE_MILLIS = 30L * DIA_MILLIS;
    private static final int MAX_AVISOS = 60;

    private static final String PREF = "recordatorios";
    private static final String K_IDS = "ids_programados";
    private static final String K_AVISADAS = "ids_avisados";

    private RecordatorioTomas() {
    }

    /** Crea el canal de notificaciones. Es idempotente. */
    public static void crearCanal(Context contexto) {
        NotificationManager gestor = contexto.getSystemService(NotificationManager.class);
        if (gestor == null) {
            return;
        }
        NotificationChannel canal = new NotificationChannel(
                CANAL_ID,
                contexto.getString(R.string.notif_canal_nombre),
                NotificationManager.IMPORTANCE_HIGH);
        canal.setDescription(contexto.getString(R.string.notif_canal_descripcion));
        gestor.createNotificationChannel(canal);
    }

    /**
     * Cancela las alarmas anteriores y programa un aviso por cada toma
     * pendiente futura del usuario. Debe ejecutarse fuera del hilo principal.
     */
    public static void reprogramar(Context contexto, long idUsuario) {
        Context app = contexto.getApplicationContext();
        cancelarProgramados(app);

        if (idUsuario <= 0 || !Sesion.notificaciones(app)) {
            return;
        }

        crearCanal(app);
        List<TomaDetalle> pendientes = new TomaReposity(app).pendientes(idUsuario);
        long ahora = System.currentTimeMillis();
        long limite = ahora + HORIZONTE_MILLIS;

        Set<String> avisadas = new HashSet<>(
                prefs(app).getStringSet(K_AVISADAS, new HashSet<>()));
        Set<String> ids = new HashSet<>();
        int programados = 0;
        for (TomaDetalle detalle : pendientes) {
            if (detalle == null || detalle.toma == null) {
                continue;
            }
            // Las tomas pasadas ya no necesitan aviso.
            if (detalle.fechaHora <= ahora || detalle.fechaHora > limite) {
                continue;
            }

            long aviso = detalle.fechaHora - MINUTOS_ANTELACION * MINUTO_MILLIS;
            if (aviso <= ahora) {
                // Si la toma se crea con menos de 5 minutos de margen, se avisa
                // de inmediato. Si ya se avisó, no se repite al volver a la app.
                if (avisadas.contains(String.valueOf(detalle.toma.id))) {
                    continue;
                }
                aviso = ahora + 5000L;
            }

            if (programar(app, detalle, aviso)) {
                ids.add(String.valueOf(detalle.toma.id));
                programados++;
            }
            if (programados >= MAX_AVISOS) {
                break;
            }
        }

        prefs(app).edit().putStringSet(K_IDS, ids).apply();
    }

    /** Cancela la alarma de una toma concreta (por ejemplo al borrarla). */
    public static void cancelar(Context contexto, long idToma) {
        Context app = contexto.getApplicationContext();
        if (idToma <= 0) {
            return;
        }
        AlarmManager gestor = app.getSystemService(AlarmManager.class);
        if (gestor != null) {
            gestor.cancel(pendingIntent(app, idToma));
        }
        Set<String> ids = new HashSet<>(prefs(app).getStringSet(K_IDS, new HashSet<>()));
        Set<String> avisadas = new HashSet<>(
                prefs(app).getStringSet(K_AVISADAS, new HashSet<>()));
        ids.remove(String.valueOf(idToma));
        avisadas.remove(String.valueOf(idToma));
        prefs(app).edit()
                .putStringSet(K_IDS, ids)
                .putStringSet(K_AVISADAS, avisadas)
                .apply();
    }

    /** Registra que una toma ya ha generado su notificación. */
    public static void marcarAvisada(Context contexto, long idToma) {
        SharedPreferences preferencias = prefs(contexto.getApplicationContext());
        Set<String> ids = new HashSet<>(preferencias.getStringSet(K_AVISADAS, new HashSet<>()));
        if (ids.add(String.valueOf(idToma))) {
            preferencias.edit().putStringSet(K_AVISADAS, ids).apply();
        }
    }

    /** Cancela todos los avisos programados. */
    public static void cancelarTodos(Context contexto) {
        Context app = contexto.getApplicationContext();
        cancelarProgramados(app);
        prefs(app).edit().remove(K_AVISADAS).apply();
    }

    private static void cancelarProgramados(Context contexto) {
        AlarmManager gestor = contexto.getSystemService(AlarmManager.class);
        Set<String> ids = new HashSet<>(prefs(contexto).getStringSet(K_IDS, new HashSet<>()));
        if (gestor != null) {
            for (String id : ids) {
                try {
                    gestor.cancel(pendingIntent(contexto, Long.parseLong(id)));
                } catch (NumberFormatException ignored) {
                    // Un identificador corrupto no debe impedir cancelar el resto.
                }
            }
        }
        prefs(contexto).edit().remove(K_IDS).apply();
    }

    private static boolean programar(Context contexto, TomaDetalle detalle, long avisoMillis) {
        AlarmManager gestor = contexto.getSystemService(AlarmManager.class);
        if (gestor == null) {
            return false;
        }

        Intent intent = new Intent(contexto, RecordatorioReceiver.class);
        intent.putExtra(EXTRA_ID_TOMA, detalle.toma.id);
        intent.putExtra(EXTRA_MEDICAMENTO, detalle.nombreMedicamento);
        intent.putExtra(EXTRA_FECHA_HORA, detalle.fechaHora);
        int requestCode = (int) (detalle.toma.id & 0x7fffffff);
        PendingIntent pendiente = PendingIntent.getBroadcast(contexto, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                    && !gestor.canScheduleExactAlarms()) {
                // Sin permiso de alarmas exactas se usa una alarma inexacta:
                // puede retrasarse unos minutos, pero el aviso no se pierde.
                gestor.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, avisoMillis, pendiente);
            } else {
                gestor.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, avisoMillis, pendiente);
            }
            return true;
        } catch (SecurityException e) {
            try {
                gestor.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, avisoMillis, pendiente);
                return true;
            } catch (SecurityException ex) {
                return false;
            }
        }
    }

    private static PendingIntent pendingIntent(Context contexto, long idToma) {
        Intent intent = new Intent(contexto, RecordatorioReceiver.class);
        intent.putExtra(EXTRA_ID_TOMA, idToma);
        int requestCode = (int) (idToma & 0x7fffffff);
        return PendingIntent.getBroadcast(contexto, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static SharedPreferences prefs(Context contexto) {
        return contexto.getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }
}
