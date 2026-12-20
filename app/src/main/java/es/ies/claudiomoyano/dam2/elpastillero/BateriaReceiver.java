package es.ies.claudiomoyano.dam2.elpastillero;

import android.Manifest;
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
import android.telephony.SmsManager;
import android.text.TextUtils;
import android.widget.Toast;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

/**
 * Recibe el aviso de batería baja del sistema ({@link Intent#ACTION_BATTERY_LOW})
 * y comprueba el nivel real de la batería. Si es inferior al umbral configurado
 * (15 % por defecto), muestra un aviso al usuario (Toast y notificación) y, si
 * la alerta SMS está activada, envía un SMS al teléfono configurado.
 *
 * <p>También se registra dinámicamente para {@link Intent#ACTION_BATTERY_CHANGED}
 * mientras hay una actividad visible, de modo que el aviso aparece aunque el
 * sistema no envíe el broadcast de batería baja (por ejemplo, al bajar el nivel
 * manualmente en un emulador).</p>
 */
public class BateriaReceiver extends BroadcastReceiver {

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
        int umbral = Sesion.umbralBateria(context);
        if (porcentaje >= umbral) {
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

        enviarSmsAlerta(context);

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
        canal.setDescription(context.getString(R.string.bateria_canal_descripcion,
                Sesion.umbralBateria(context)));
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

    /**
     * Envía el SMS de alerta si la función está activada y hay un teléfono
     * configurado. Comprueba en tiempo de ejecución que el permiso
     * {@code SEND_SMS} sigue concedido antes de usarlo.
     */
    private static void enviarSmsAlerta(Context context) {
        if (!Sesion.smsAlertaActiva(context)) {
            return;
        }

        String telefono = Sesion.telefonoAviso(context);
        if (TextUtils.isEmpty(telefono)) {
            return;
        }

        if (ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS)
                != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(context, R.string.alerta_sms_sin_permiso, Toast.LENGTH_LONG).show();
            return;
        }

        SmsManager smsManager = obtenerSmsManager(context);
        if (smsManager == null) {
            Toast.makeText(context, R.string.alerta_sms_error_envio, Toast.LENGTH_LONG).show();
            return;
        }

        try {
            smsManager.sendTextMessage(telefono, null,
                    context.getString(R.string.alerta_sms_mensaje), null, null);
            Toast.makeText(context,
                    context.getString(R.string.alerta_sms_enviado, telefono),
                    Toast.LENGTH_LONG).show();
        } catch (RuntimeException e) {
            Toast.makeText(context, R.string.alerta_sms_error_envio, Toast.LENGTH_LONG).show();
        }
    }

    /**
     * Obtiene el servicio de SMS. En Android 12 o superior se usa el servicio
     * del sistema; en versiones anteriores hay que usar el método estático,
     * que está obsoleto pero sigue siendo la única alternativa disponible.
     */
    @SuppressWarnings("deprecation")
    private static SmsManager obtenerSmsManager(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return context.getSystemService(SmsManager.class);
        }
        return SmsManager.getDefault();
    }
}
