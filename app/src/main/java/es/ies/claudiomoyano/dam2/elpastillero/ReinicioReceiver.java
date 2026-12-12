package es.ies.claudiomoyano.dam2.elpastillero;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * Vuelve a programar los recordatorios después de reiniciar el dispositivo,
 * actualizar la aplicación o cambiar la hora o la zona horaria.
 *
 * <p>Android borra las alarmas al apagar el teléfono, por lo que es necesario
 * recuperarlas con {@link RecordatorioTomas#reprogramar(Context, long)}.</p>
 */
public class ReinicioReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        String accion = intent.getAction();
        if (!Intent.ACTION_BOOT_COMPLETED.equals(accion)
                && !Intent.ACTION_MY_PACKAGE_REPLACED.equals(accion)
                && !Intent.ACTION_TIME_CHANGED.equals(accion)
                && !Intent.ACTION_TIMEZONE_CHANGED.equals(accion)) {
            return;
        }

        final Context app = context.getApplicationContext();
        final long idUsuario = Sesion.id(app);
        final PendingResult resultado = goAsync();
        AppExecutors.io(() -> {
            try {
                RecordatorioTomas.crearCanal(app);
                RecordatorioTomas.reprogramar(app, idUsuario);
            } finally {
                resultado.finish();
            }
        });
    }
}
