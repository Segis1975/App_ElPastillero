package es.ies.claudiomoyano.dam2.elpastillero;

import android.Manifest;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.BitmapFactory;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import es.ies.claudiomoyano.dam2.elpastillero.clases.Toma;
import es.ies.claudiomoyano.dam2.elpastillero.db.TomaReposity;

/**
 * Recibe la alarma de una toma y publica la notificación de recordatorio.
 *
 * <p>Antes de notificar se comprueba en la base de datos que la toma sigue
 * pendiente: si el usuario ya la marcó como tomada o la eliminó, el aviso se
 * descarta.</p>
 */
public class RecordatorioReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (!Sesion.notificaciones(context)) {
            return;
        }

        final long idToma = intent.getLongExtra(RecordatorioTomas.EXTRA_ID_TOMA, -1);
        if (idToma <= 0) {
            return;
        }
        final String medicamento = intent.getStringExtra(RecordatorioTomas.EXTRA_MEDICAMENTO);
        final long fechaHora = intent.getLongExtra(RecordatorioTomas.EXTRA_FECHA_HORA, 0);

        final Context app = context.getApplicationContext();
        final PendingResult resultado = goAsync();
        AppExecutors.io(() -> {
            try {
                Toma toma = new TomaReposity(app).porId(idToma);
                boolean siguePendiente = toma != null
                        && TomaReposity.ESTADO_PENDIENTE.equalsIgnoreCase(toma.estado);
                if (siguePendiente) {
                    mostrar(app, idToma, medicamento, fechaHora);
                    RecordatorioTomas.marcarAvisada(app, idToma);
                }
            } finally {
                resultado.finish();
            }
        });
    }

    private void mostrar(Context context, long idToma, String medicamento, long fechaHora) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(context,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        RecordatorioTomas.crearCanal(context);

        String nombre = (medicamento == null || medicamento.trim().isEmpty())
                ? context.getString(R.string.app_name)
                : medicamento;
        String hora = fechaHora > 0 ? FechaUtil.hora(fechaHora) : "";
        String texto = context.getString(R.string.notif_texto_toma, nombre, hora);

        long idUsuario = Sesion.id(context);
        Intent abrir = new Intent(context, TomaListActivity.class);
        abrir.putExtra("idUsuario", idUsuario);
        abrir.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);

        int requestCode = (int) (idToma & 0x7fffffff);
        PendingIntent contenido = PendingIntent.getActivity(context, requestCode, abrir,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder notificacion =
                new NotificationCompat.Builder(context, RecordatorioTomas.CANAL_ID)
                        .setSmallIcon(R.drawable.ic_notificacion)
                        .setLargeIcon(BitmapFactory.decodeResource(
                                context.getResources(), R.drawable.ic_notificacion_large))
                        .setContentTitle(context.getString(R.string.notif_titulo_toma))
                        .setContentText(texto)
                        .setStyle(new NotificationCompat.BigTextStyle().bigText(texto))
                        .setPriority(NotificationCompat.PRIORITY_HIGH)
                        .setCategory(NotificationCompat.CATEGORY_REMINDER)
                        .setAutoCancel(true)
                        .setContentIntent(contenido);

        NotificationManagerCompat.from(context).notify(requestCode, notificacion.build());
    }
}
