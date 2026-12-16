package es.ies.claudiomoyano.dam2.elpastillero;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.Configuration;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

/**
 * Actividad base que aplica el tamaño de letra elegido en Ajustes.
 * Se aplica en attachBaseContext para que afecte a todos los textos de la pantalla.
 *
 * <p>También escucha los cambios de batería mientras la actividad está visible
 * y comprueba el nivel al abrirse para avisar si baja del 15 %.</p>
 */
public abstract class BaseActivity extends AppCompatActivity {

    private BateriaReceiver bateriaReceiver;
    private boolean bateriaRegistrado;

    @Override
    protected void attachBaseContext(Context newBase) {
        Configuration configuracion = new Configuration(newBase.getResources().getConfiguration());
        configuracion.fontScale = Sesion.escalaLetra(newBase);
        super.attachBaseContext(newBase.createConfigurationContext(configuracion));
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (!bateriaRegistrado) {
            bateriaReceiver = new BateriaReceiver();
            IntentFilter filtro = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
            ContextCompat.registerReceiver(this, bateriaReceiver, filtro,
                    ContextCompat.RECEIVER_EXPORTED);
            bateriaRegistrado = true;
        }
        // Comprueba el nivel actual aunque no se haya recibido ningún broadcast.
        BateriaReceiver.comprobarNivel(this);
    }

    @Override
    protected void onStop() {
        if (bateriaRegistrado) {
            unregisterReceiver(bateriaReceiver);
            bateriaReceiver = null;
            bateriaRegistrado = false;
        }
        super.onStop();
    }
}
