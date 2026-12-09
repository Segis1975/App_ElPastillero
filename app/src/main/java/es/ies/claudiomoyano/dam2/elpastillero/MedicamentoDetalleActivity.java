package es.ies.claudiomoyano.dam2.elpastillero;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import es.ies.claudiomoyano.dam2.elpastillero.Fragments.DatosMedicamentoFragment;
import es.ies.claudiomoyano.dam2.elpastillero.Fragments.FotoMedicamentoFragment;
import es.ies.claudiomoyano.dam2.elpastillero.clases.Medicamento;
import es.ies.claudiomoyano.dam2.elpastillero.db.MedicamentoReposity;
import es.ies.claudiomoyano.dam2.elpastillero.db.TomaReposity;
import es.ies.claudiomoyano.dam2.elpastillero.dialog.DialogConfirmar;
import es.ies.claudiomoyano.dam2.elpastillero.dialog.DialogFechaHora;

/**
 * Ficha del medicamento con dos pestañas: Datos y Foto.
 *
 * <p>La actividad es la dueña del medicamento y del estado de favorito. Los
 * fragments solo pintan la información y se comunican con la actividad para
 * cambiar el favorito o recargar los datos. Así el TextView del favorito y el
 * botón del fragment siempre quedan sincronizados.</p>
 */
public class MedicamentoDetalleActivity extends BaseActivity
        implements DialogConfirmar.OnConfirmarListener, DialogFechaHora.OnFechaHoraListener {

    public static final String EXTRA_ID = "extra_id_medicamento";

    private static final String ESTADO_PESTANA = "estado_pestana";
    private static final int PESTANA_DATOS = 0;
    private static final int PESTANA_FOTO = 1;

    private MedicamentoReposity repositorio;
    private TomaReposity tomaReposity;
    private long idMedicamento = -1;
    private long idUsuario = -1;
    private Medicamento medicamento;
    private TextView txtFavorito;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_medicamento_detalle);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(R.string.detalle_titulo);
        }

        idMedicamento = getIntent().getLongExtra(EXTRA_ID, -1);
        idUsuario = resolverIdUsuario();
        repositorio = new MedicamentoReposity(this);
        tomaReposity = new TomaReposity(this);

        txtFavorito = findViewById(R.id.txtFavorito);
        Button btnDatos = findViewById(R.id.btnDatos);
        Button btnFoto = findViewById(R.id.btnFoto);

        btnDatos.setOnClickListener(v -> mostrarPestana(PESTANA_DATOS));
        btnFoto.setOnClickListener(v -> mostrarPestana(PESTANA_FOTO));

        // Al girar la pantalla el FragmentManager restaura el fragment visible;
        // solo se coloca uno nuevo la primera vez.
        if (savedInstanceState == null) {
            mostrarPestana(PESTANA_DATOS);
        }

        actualizarTextoFavorito();
    }

    @Override
    protected void onResume() {
        super.onResume();
        cargar();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(ESTADO_PESTANA, pestanaVisible());
    }

    private long resolverIdUsuario() {
        long id = Sesion.id(this);
        if (id <= 0) {
            id = getIntent().getLongExtra("idUsuario", -1);
        }
        if (id <= 0) {
            id = getIntent().getLongExtra("id", -1);
        }
        return id;
    }

    /** Sustituye el fragment del contenedor por la pestaña indicada. */
    private void mostrarPestana(int pestana) {
        Fragment fragment = pestana == PESTANA_FOTO
                ? FotoMedicamentoFragment.nuevaInstancia(idMedicamento)
                : DatosMedicamentoFragment.nuevaInstancia(idMedicamento);

        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.contenedorFragment, fragment)
                .commit();
    }

    private int pestanaVisible() {
        Fragment actual = getSupportFragmentManager()
                .findFragmentById(R.id.contenedorFragment);
        return actual instanceof FotoMedicamentoFragment ? PESTANA_FOTO : PESTANA_DATOS;
    }

    private void cargar() {
        if (idMedicamento <= 0) {
            Toast.makeText(this, R.string.detalle_no_encontrado, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        final long id = idMedicamento;
        AppExecutors.io(() -> repositorio.porId(id), m -> {
            if (isFinishing() || isDestroyed()) {
                return;
            }
            if (m == null) {
                Toast.makeText(this, R.string.detalle_no_encontrado, Toast.LENGTH_SHORT).show();
                finish();
                return;
            }
            medicamento = m;
            if (getSupportActionBar() != null && !TextUtils.isEmpty(m.nombre)) {
                getSupportActionBar().setTitle(m.nombre);
            }
            actualizarTextoFavorito();
            notificarFavoritoAlFragment();
        });
    }

    /** Actualiza el TextView de la actividad con el medicamento favorito. */
    private void actualizarTextoFavorito() {
        if (txtFavorito == null) {
            return;
        }
        if (medicamento != null && medicamento.favorito) {
            txtFavorito.setText(getString(R.string.detalle_favorito_actual, medicamento.nombre));
        } else {
            txtFavorito.setText(R.string.detalle_favorito_ninguno);
        }
    }

    /**
     * Lo llama el botón Favorito del fragment. La actividad invierte el estado,
     * actualiza el TextView y lo guarda en la base de datos.
     */
    public void cambiarFavorito() {
        if (medicamento == null) {
            return;
        }
        medicamento.favorito = !medicamento.favorito;
        actualizarTextoFavorito();
        notificarFavoritoAlFragment();

        final Medicamento m = medicamento;
        AppExecutors.io(() -> repositorio.actualizar(m), resultado -> {
        });
    }

    public boolean esFavorito() {
        return medicamento != null && medicamento.favorito;
    }

    private void notificarFavoritoAlFragment() {
        Fragment actual = getSupportFragmentManager()
                .findFragmentById(R.id.contenedorFragment);
        if (actual instanceof DatosMedicamentoFragment) {
            ((DatosMedicamentoFragment) actual).actualizarBotonFavorito(esFavorito());
        }
    }

    /** Recarga el fragment de datos tras registrar, marcar o borrar una toma. */
    public void recargarDatos() {
        Fragment actual = getSupportFragmentManager()
                .findFragmentById(R.id.contenedorFragment);
        if (actual instanceof DatosMedicamentoFragment) {
            ((DatosMedicamentoFragment) actual).recargar();
        }
    }

    private void confirmarBorrado() {
        DialogConfirmar.newInstance(R.string.detalle_eliminar_titulo, R.string.detalle_eliminar_msg)
                .show(getSupportFragmentManager(), "borrar_medicamento");
    }

    @Override
    public void onConfirmar() {
        if (medicamento == null) {
            return;
        }
        final long idBorrar = medicamento.id;
        AppExecutors.io(() -> repositorio.borrar(idBorrar), resultado -> {
            if (isFinishing() || isDestroyed()) {
                return;
            }
            Toast.makeText(this, R.string.borrado_ok, Toast.LENGTH_SHORT).show();
            finish();
        });
    }

    @Override
    public void onFechaHora(int anio, int mes, int dia, int hora, int minuto) {
        if (idMedicamento <= 0) {
            return;
        }
        final long millis = FechaUtil.aMillis(anio, mes, dia, hora, minuto);
        final long id = idMedicamento;
        AppExecutors.io(() -> tomaReposity.insertarToma(id, millis), nuevoId -> {
            if (isFinishing() || isDestroyed()) {
                return;
            }
            if (nuevoId != null && nuevoId > 0) {
                Toast.makeText(this, R.string.toma_marcada, Toast.LENGTH_SHORT).show();
            }
            recargarDatos();
        });
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_detalle, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int itemId = item.getItemId();
        if (itemId == android.R.id.home) {
            finish();
            return true;
        }
        if (itemId == R.id.action_editar) {
            if (medicamento != null) {
                Intent intent = new Intent(this, MedicamentoEdicionActivity.class);
                intent.putExtra(MedicamentoEdicionActivity.EXTRA_ID, medicamento.id);
                intent.putExtra("idUsuario", idUsuario);
                startActivity(intent);
            }
            return true;
        }
        if (itemId == R.id.action_eliminar) {
            confirmarBorrado();
            return true;
        }
        if (itemId == R.id.action_acerca) {
            startActivity(new Intent(this, AcercaDeActivity.class));
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
