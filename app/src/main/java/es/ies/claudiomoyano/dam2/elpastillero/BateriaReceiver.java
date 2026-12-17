package es.ies.claudiomoyano.dam2.elpastillero;

import android.Manifest;
import android.app.AlertDialog;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.os.BatteryManager;
import android.os.Build;
import android.os.SystemClock;
import android.widget.Toast;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

/**
 * Recibe el aviso de batería baja del sistema ({@link Intent#ACTION_BATTERY_LOW})
 * y comprueba el nivel real de la batería. Si es inferior al 15 %, muestra un
 * aviso al usuario (Toast y notificación).
 *
 * <p>También se registra dinámicamente para {@link Intent#ACTION_BATTERY_CHANGED}
 * mientras hay una actividad visible, de modo que el aviso aparece aunque el
 * sistema no envíe el broadcast de batería baja (por ejemplo, al bajar el nivel
 * manualmente en un emulador).</p>
 */
public class BateriaReceiver extends BroadcastReceiver {

    /** Porcentaje por debajo del cual se avisa al usuario. */
    public static final int UMBRAL_BATERIA_BAJA = 15;

    private static final String CANAL_ID = "bateria_baja";
    private static final int NOTIFICACION_ID = 2001;
    private static final long VENTANA_DUPLICADOS_MS = 1500;

    /** Evita repetir el aviso con cada cambio de porcentaje mientras siga siendo bajo. */
    private static boolean avisada;
    private static long ultimoAvisoMs;

    @Override
    public void onReceive(Context context, Intent intent) {
        if (context == null || intent == null || intent.getAction() == null) {
            return;
        }

        String accion = intent.getAction();
        if (Intent.ACTION_BATTERY_OKAY.equals(accion)) {
            avisada = false;
        } else if (Intent.ACTION_BATTERY_LOW.equals(accion)) {
            comprobarNivel(context, leerNivelSticky(context), true);
        } else if (Intent.ACTION_BATTERY_CHANGED.equals(accion)) {
            comprobarNivel(context, intent, false);
        }
    }

    /**
     * Comprueba el nivel actual de la batería al abrir una pantalla, por si la
     * batería ya estaba por debajo del umbral antes de registrar el receptor.
     */
    public static void comprobarNivel(Context context) {
        if (context == null) {
            return;
        }
        comprobarNivel(context, leerNivelSticky(context), false);
    }

    /** Devuelve el broadcast sticky con el último estado de la batería. */
    private static Intent leerNivelSticky(Context context) {
        return context.registerReceiver(null,
                new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
    }

    private static void comprobarNivel(Context context, Intent bateria, boolean esAvisoBateriaBaja) {
        if (bateria == null) {
            return;
        }

        int nivel = bateria.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int escala = bateria.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
        if (nivel < 0 || escala <= 0) {
            return;
        }

        int porcentaje = Math.round(nivel * 100f / escala);
        if (porcentaje >= UMBRAL_BATERIA_BAJA) {
            avisada = false;
            return;
        }

        long ahora = SystemClock.elapsedRealtime();
        if (esAvisoBateriaBaja) {
            // Puede llegar junto a BATTERY_CHANGED: no duplicar el mismo aviso.
            if (ahora - ultimoAvisoMs < VENTANA_DUPLICADOS_MS) {
                return;
            }
        } else if (avisada) {
            return;
        }

        avisada = true;
        ultimoAvisoMs = ahora;
        mostrarAviso(context.getApplicationContext(), porcentaje);
    }

    private static void mostrarAviso(Context context, int porcentaje) {
        String mensaje = context.getString(R.string.bateria_baja_aviso, porcentaje);

        Toast.makeText(context, mensaje, Toast.LENGTH_LONG).show();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(context,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        NotificationManager gestor =
                context.getSystemService(NotificationManager.class);
        if (gestor == null) {
            return;
        }

        NotificationChannel canal = new NotificationChannel(
                CANAL_ID,
                context.getString(R.string.bateria_canal_nombre),
                NotificationManager.IMPORTANCE_HIGH);
        canal.setDescription(context.getString(R.string.bateria_canal_descripcion));
        gestor.createNotificationChannel(canal);

        NotificationCompat.Builder notificacion =
                new NotificationCompat.Builder(context, CANAL_ID)
                        .setSmallIcon(R.drawable.ic_notificacion)
                        .setContentTitle(context.getString(R.string.bateria_baja_titulo))
                        .setContentText(mensaje)
                        .setStyle(new NotificationCompat.BigTextStyle().bigText(mensaje))
                        .setPriority(NotificationCompat.PRIORITY_HIGH)
                        .setCategory(NotificationCompat.CATEGORY_STATUS).setAutoCancel(true);
        NotificationManagerCompat.from(context).notify(NOTIFICACION_ID, notificacion.build());
    }
}
