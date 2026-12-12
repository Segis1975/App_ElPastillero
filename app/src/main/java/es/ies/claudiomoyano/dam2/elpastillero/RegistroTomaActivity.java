package es.ies.claudiomoyano.dam2.elpastillero;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.MenuItem;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;

import es.ies.claudiomoyano.dam2.elpastillero.fragments.RegistroTomaFragment;
import es.ies.claudiomoyano.dam2.elpastillero.db.MedicamentoReposity;
import es.ies.claudiomoyano.dam2.elpastillero.db.TomaReposity;

/**
 * Pantalla de registro de tomas (equivalente a PartidaActivity).
 *
 * <p>Contiene un {@link RegistroTomaFragment} y actúa como su callback: cuando
 * el fragment avisa de que se ha guardado una toma, la actividad la inserta en
 * la base de datos y actualiza el contador que se muestra en la parte superior.
 * El fragment recibe el id del medicamento por un Bundle.</p>
 */
public class RegistroTomaActivity extends BaseActivity
        implements RegistroTomaFragment.CallbackToma {

    public static final String EXTRA_ID_MEDICAMENTO = "extra_id_medicamento";

    private long idMedicamento = -1;
    private MedicamentoReposity repositorio;
    private TomaReposity tomaReposity;
    private TextView txtContadorTomas;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_registro_toma);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(R.string.registro_toma_titulo);
        }

        idMedicamento = getIntent().getLongExtra(EXTRA_ID_MEDICAMENTO, -1);
        if (idMedicamento <= 0) {
            Toast.makeText(this, R.string.detalle_no_encontrado, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        repositorio = new MedicamentoReposity(this);
        tomaReposity = new TomaReposity(this);
        txtContadorTomas = findViewById(R.id.txtContadorTomas);

        // El FragmentManager restaura el fragment al girar; solo se añade la
        // primera vez. El id del medicamento viaja en el Bundle del fragment.
        if (savedInstanceState == null) {
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.contenedorRegistroToma,
                            RegistroTomaFragment.newInstance(idMedicamento))
                    .commit();
        }

        cargarMedicamento();
        actualizarContador();
    }

    @Override
    protected void onResume() {
        super.onResume();
        actualizarContador();
    }

    private void cargarMedicamento() {
        if (idMedicamento <= 0) {
            return;
        }
        final long id = idMedicamento;
        AppExecutors.io(() -> repositorio.porId(id), m -> {
            if (m == null || isFinishing() || isDestroyed()) {
                return;
            }
            if (getSupportActionBar() != null && !TextUtils.isEmpty(m.nombre)) {
                getSupportActionBar().setTitle(m.nombre);
            }
        });
    }

    /** Cuenta las tomas actuales del medicamento y actualiza el TextView. */
    private void actualizarContador() {
        if (idMedicamento <= 0 || txtContadorTomas == null) {
            return;
        }
        final long id = idMedicamento;
        AppExecutors.io(
                () -> tomaReposity.porMedicamento(id).size(),
                total -> {
                    if (isFinishing() || isDestroyed() || total == null) {
                        return;
                    }
                    txtContadorTomas.setText(
                            getString(R.string.registro_toma_contador, total));
                });
    }

    @Override
    public void onTomaGuardada(long fechaHoraMillis) {
        if (idMedicamento <= 0) {
            return;
        }
        final long id = idMedicamento;
        AppExecutors.io(
                () -> tomaReposity.insertarToma(id, fechaHoraMillis),
                nuevoId -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    if (nuevoId != null && nuevoId > 0) {
                        Toast.makeText(this, R.string.toma_marcada, Toast.LENGTH_SHORT).show();
                        actualizarContador();
                        final long usuario = Sesion.id(this);
                        AppExecutors.io(() ->
                                RecordatorioTomas.reprogramar(getApplicationContext(), usuario));
                    } else {
                        Toast.makeText(this, R.string.toma_error, Toast.LENGTH_SHORT).show();
                    }
                });
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
