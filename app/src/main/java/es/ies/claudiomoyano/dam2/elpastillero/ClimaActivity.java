
package es.ies.claudiomoyano.dam2.elpastillero;

import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.button.MaterialButton;

import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Pantalla del clima: el usuario escribe una localidad y se muestra la
 * temperatura actual que devuelve la API de Open-Meteo.
 */
public class ClimaActivity extends BaseActivity {

    private static final String PREFERENCIAS = "clima";
    private static final String CLAVE_ULTIMA_LOCALIDAD = "ultima_localidad";
    private static final Locale ESPANOL = Locale.forLanguageTag("es-ES");

    private final ExecutorService ejecutor = Executors.newSingleThreadExecutor();
    private final Handler principal = new Handler(Looper.getMainLooper());

    private EditText edtLocalidad;
    private MaterialButton btnConsultar;
    private ProgressBar progressBar;
    private TextView txtError;
    private View tarjetaResultado;
    private TextView txtLugar;
    private TextView txtHora;
    private TextView txtTemperatura;
    private TextView txtCielo;
    private TextView txtSensacion;
    private TextView txtHumedad;
    private TextView txtViento;
    private TextView txtLluvia;
    private View filaLluvia;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_clima);

        edtLocalidad = findViewById(R.id.edtLocalidad);
        btnConsultar = findViewById(R.id.btnConsultar);
        progressBar = findViewById(R.id.progressBar);
        txtError = findViewById(R.id.txtError);
        tarjetaResultado = findViewById(R.id.tarjetaResultado);
        txtLugar = findViewById(R.id.txtLugar);
        txtHora = findViewById(R.id.txtHora);
        txtTemperatura = findViewById(R.id.txtTemperatura);
        txtCielo = findViewById(R.id.txtCielo);
        txtSensacion = findViewById(R.id.txtSensacion);
        txtHumedad = findViewById(R.id.txtHumedad);
        txtViento = findViewById(R.id.txtViento);
        txtLluvia = findViewById(R.id.txtLluvia);
        filaLluvia = findViewById(R.id.filaLluvia);


        btnConsultar.setOnClickListener(v -> consultar());

        edtLocalidad.setOnEditorActionListener((v, accion, evento) -> {
            if (accion == EditorInfo.IME_ACTION_SEARCH) {
                consultar();
                return true;
            }
            return false;
        });
    }

    /** Valida la entrada, lanza la petición y actualiza la pantalla. */
    private void consultar() {
        String localidad = edtLocalidad.getText() == null
                ? ""
                : edtLocalidad.getText().toString().trim();

        if (localidad.isEmpty()) {
            AlertDialog.Builder pError = new AlertDialog.Builder(this);
            pError.setTitle("ERROR");
            pError.setMessage("No has metido la localidad");
            pError.setPositiveButton("Aceptar", (dialogInterface, i) -> {});
            pError.create().show();
            return;
        }
        ocultarTeclado();
        mostrarCargando(true);
        ejecutor.execute(() -> {
            try {
                ClimaApi.Resultado resultado = ClimaApi.consultar(localidad);
                principal.post(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    mostrarCargando(false);
                    if (resultado == null) {
                        mostrarError(getString(R.string.clima_error_no_encontrada, localidad));
                    } else {
                        guardarUltimaLocalidad(localidad);
                        mostrarResultado(resultado);
                    }
                });
            } catch (Exception e) {
                principal.post(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    mostrarCargando(false);
                    mostrarError(getString(R.string.clima_error_conexion));
                });
            }
        });
    }

    private void mostrarResultado(ClimaApi.Resultado resultado) {
        txtError.setVisibility(View.GONE);

        txtLugar.setText(resultado.lugar);
        if (resultado.horaLocal == null || resultado.horaLocal.isEmpty()) {
            txtHora.setVisibility(View.GONE);
        } else {
            txtHora.setVisibility(View.VISIBLE);
            txtHora.setText(getString(R.string.clima_hora, resultado.horaLocal));
        }
        txtTemperatura.setText(String.format(ESPANOL, "%.1f ºC", resultado.temperatura));
        txtCielo.setText(ClimaApi.descripcionCielo(resultado.codigoClima, resultado.deDia));

        txtSensacion.setText(formatear(resultado.sensacion, "%.1f ºC"));
        txtHumedad.setText(formatear(resultado.humedad, "%.0f %%"));
        txtViento.setText(formatear(resultado.viento, "%.1f km/h"));

        if (resultado.lluvia > 0) {
            filaLluvia.setVisibility(View.VISIBLE);
            txtLluvia.setText(String.format(ESPANOL, "%.1f mm", resultado.lluvia));
        } else {
            filaLluvia.setVisibility(View.GONE);
        }

        tarjetaResultado.setVisibility(View.VISIBLE);
    }

    /** Da formato a un valor que puede no venir en la respuesta de la API. */
    private String formatear(double valor, String patron) {
        if (Double.isNaN(valor)) {
            return getString(R.string.clima_sin_dato);
        }
        return String.format(ESPANOL, patron, valor);
    }

    private void mostrarError(String mensaje) {
        tarjetaResultado.setVisibility(View.GONE);
        txtError.setText(mensaje);
        txtError.setVisibility(View.VISIBLE);
    }

    private void mostrarCargando(boolean cargando) {
        progressBar.setVisibility(cargando ? View.VISIBLE : View.GONE);
        btnConsultar.setEnabled(!cargando);
        btnConsultar.setText(cargando ? R.string.clima_consultando : R.string.clima_consultar);
    }

    private void guardarUltimaLocalidad(String localidad) {
        getSharedPreferences(PREFERENCIAS, Context.MODE_PRIVATE)
                .edit()
                .putString(CLAVE_ULTIMA_LOCALIDAD, localidad)
                .apply();
    }

    private void ocultarTeclado() {
        InputMethodManager teclado =
                (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (teclado != null) {
            teclado.hideSoftInputFromWindow(edtLocalidad.getWindowToken(), 0);
        }
    }

    @Override
    protected void onDestroy() {
        ejecutor.shutdownNow();
        super.onDestroy();
    }
}