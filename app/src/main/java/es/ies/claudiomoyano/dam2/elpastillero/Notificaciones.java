
package es.ies.claudiomoyano.dam2.elpastillero;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.annotation.RequiresPermission;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import es.ies.claudiomoyano.dam2.elpastillero.clases.Medicamento;

    public class Notificaciones {

        private static final String CANAL_ID = "canal_pastillero";
        private static final String CANAL_NOMBRE = "Notificaciones de medicamentos";

        // Crear el canal de notificaciones
        public static void crearCanal(Context context) {

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

                NotificationChannel canal = new NotificationChannel(
                        CANAL_ID,
                        CANAL_NOMBRE,
                        NotificationManager.IMPORTANCE_DEFAULT
                );

                canal.setDescription("Avisos de ElPastillero");

                NotificationManager gestor =
                        context.getSystemService(NotificationManager.class);

                gestor.createNotificationChannel(canal);
            }
        }

        // Comprobar permiso
        private static boolean tienePermiso(Context context) {

            if (Build.VERSION.SDK_INT >= 33) {
                return ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED;
            }

            return true;
        }

        // Intent para abrir la ficha del medicamento
        private static PendingIntent obtenerDestino(Context context, long id) {

            Intent intent = new Intent(
                    context,
                    MedicamentoDetalleActivity.class
            );

            intent.putExtra(MedicamentoDetalleActivity.EXTRA_ID, id);

            return PendingIntent.getActivity(
                    context,
                    (int) id,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT |
                            PendingIntent.FLAG_IMMUTABLE
            );
        }

        // NOTIFICACIÓN 1: medicamento sin fotografía
        @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
        public static void medicamentoSinFoto(
                Context context, long id, String nombre) {

            if (!tienePermiso(context)) return;

            NotificationCompat.Builder notificacion =
                    new NotificationCompat.Builder(context, CANAL_ID)
                            .setSmallIcon(R.drawable.ic_notificacion)
                            .setContentTitle("Medicamento guardado")
                            .setContentText(
                                    nombre + " se ha guardado sin fotografía."
                            )
                            .setStyle(new NotificationCompat.BigTextStyle()
                                    .bigText("Has guardado " + nombre +
                                            " sin fotografía en ElPastillero."))
                            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                            .setAutoCancel(true)
                            .setContentIntent(obtenerDestino(context, id));

            NotificationManagerCompat.from(context).notify(
                    1001,
                    notificacion.build()
            );
        }

        // NOTIFICACIÓN 2: medicamento favorito
        @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
        public static void medicamentoFavorito(
                Context context, Medicamento m) {

            if (!tienePermiso(context) || m == null) return;

            String informacion =
                    "Nombre: " + m.nombre +
                            "\nPrincipio activo: " + m.principioActivo +
                            "\nDosis: " + m.dosis +
                            "\nUnidades por toma: " + m.unidadesPorToma +
                            "\nStock: " + m.stock +
                            "\nTipo: " + m.tipo +
                            "\nPresentación: " + m.presentacion;

            NotificationCompat.Builder notificacion =
                    new NotificationCompat.Builder(context, CANAL_ID)
                            .setSmallIcon(R.drawable.ic_notificacion)
                            .setContentTitle("¡Medicamento favorito!")
                            .setContentText(m.nombre)
                            .setStyle(new NotificationCompat.BigTextStyle()
                                    .bigText(informacion))
                            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                            .setAutoCancel(true)
                            .setContentIntent(
                                    obtenerDestino(context, m.id)
                            );

            NotificationManagerCompat.from(context).notify(
                    1002,
                    notificacion.build()
            );
        }
    }
