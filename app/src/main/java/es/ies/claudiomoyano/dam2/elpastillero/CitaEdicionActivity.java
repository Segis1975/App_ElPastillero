package es.ies.claudiomoyano.dam2.elpastillero;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.MenuItem;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;

import es.ies.claudiomoyano.dam2.elpastillero.clases.CitaMedica;
import es.ies.claudiomoyano.dam2.elpastillero.db.CitaMedicaReposity;
import es.ies.claudiomoyano.dam2.elpastillero.dialog.DialogFechaHora;

/**
 * Formulario de alta y edición de citas. La fecha y la hora se eligen con el
 * DialogFragment propio que contiene DatePicker y TimePicker.
 */
public class CitaEdicionActivity extends BaseActivity
        implements DialogFechaHora.OnFechaHoraListener {

    public static final String EXTRA_ID = "extra_id_cita";
    private static final String ESTADO_FECHA = "estado_fecha_cita";

    private CitaMedicaReposity repositorio;
    private long id = -1;
    private long idUsuario = -1;
    private CitaMedica cita;
    private long fechaHora = 0;

    private Spinner spEspecialidad;
    private EditText etMedico;
    private EditText etLugar;
    private EditText etNotas;
    private TextView txtFechaHoraCita;
    private TextView txtTituloCita;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cita_edicion);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        id = getIntent().getLongExtra(EXTRA_ID, -1);
        idUsuario = resolverIdUsuario();
        repositorio = new CitaMedicaReposity(this);

        spEspecialidad = findViewById(R.id.spEspecialidad);
        etMedico = findViewById(R.id.etMedico);
        etLugar = findViewById(R.id.etLugar);
        etNotas = findViewById(R.id.etNotasCita);
        txtFechaHoraCita = findViewById(R.id.txtFechaHoraCita);
        txtTituloCita = findViewById(R.id.txtTituloCita);

        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                this, R.array.especialidades, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spEspecialidad.setAdapter(adapter);

        if (savedInstanceState != null) {
            fechaHora = savedInstanceState.getLong(ESTADO_FECHA, 0);
            mostrarFecha();
        }

        if (id > 0) {
            txtTituloCita.setText(R.string.cita_editar);
            cargar(savedInstanceState == null);
        } else {
            txtTituloCita.setText(R.string.cita_nueva);
        }

        Button btnFechaHora = findViewById(R.id.btnElegirFechaHora);
        btnFechaHora.setOnClickListener(v -> DialogFechaHora
                .newInstance(fechaHora > 0 ? fechaHora : System.currentTimeMillis())
                .show(getSupportFragmentManager(), "fecha_cita"));

        findViewById(R.id.btnGuardarCita).setOnClickListener(v -> guardar());
        findViewById(R.id.btnCancelarCita).setOnClickListener(v -> finish());
    }

    private long resolverIdUsuario() {
        long usuario = Sesion.id(this);
        if (usuario <= 0) {
            usuario = getIntent().getLongExtra("idUsuario", -1);
        }
        if (usuario <= 0) {
            usuario = getIntent().getLongExtra("id", -1);
        }
        return usuario;
    }

    private void cargar(boolean aplicar) {
        final long idCita = id;
        AppExecutors.<CitaMedica>io(() -> repositorio.porId(idCita), encontrada -> {
            if (encontrada == null || isFinishing() || isDestroyed()) {
                return;
            }
            cita = encontrada;
            if (aplicar) {
                mostrar(encontrada);
            }
        });
    }

    private void mostrar(CitaMedica c) {
        etMedico.setText(c.getNombremedico());
        etLugar.setText(c.getLugar());
        etNotas.setText(c.getObservaciones());
        if (!TextUtils.isEmpty(c.getEspecialista())) {
            // Se busca la posición sin convertir el adaptador: así no hay
            // "unchecked cast" y funciona con cualquier ArrayAdapter.
            android.widget.Adapter adaptador = spEspecialidad.getAdapter();
            for (int i = 0; i < adaptador.getCount(); i++) {
                if (c.getEspecialista().contentEquals(String.valueOf(adaptador.getItem(i)))) {
                    spEspecialidad.setSelection(i);
                    break;
                }
            }
        }
        fechaHora = FechaUtil.desdeTexto(c.getFecha(), c.getHora());
        mostrarFecha();
    }

    private void mostrarFecha() {
        if (fechaHora > 0) {
            txtFechaHoraCita.setText(getString(R.string.cita_fecha_hora,
                    FechaUtil.fecha(fechaHora), FechaUtil.hora(fechaHora)));
        } else {
            txtFechaHoraCita.setText(R.string.cita_sin_fecha);
        }
    }

    private void guardar() {
        if (fechaHora <= 0) {
            Toast.makeText(this, R.string.cita_falta_fecha, Toast.LENGTH_SHORT).show();
            return;
        }
        if (idUsuario <= 0) {
            Toast.makeText(this, R.string.error_generico, Toast.LENGTH_SHORT).show();
            return;
        }
        if (id > 0 && cita == null) {
            Toast.makeText(this, R.string.error_generico, Toast.LENGTH_SHORT).show();
            return;
        }

        final boolean esNueva = id <= 0;
        final CitaMedica c = esNueva ? new CitaMedica() : cita;

        c.setFecha(FechaUtil.textoFecha(fechaHora));
        c.setHora(FechaUtil.textoHora(fechaHora));
        c.setEspecialista(spEspecialidad.getSelectedItem() == null
                ? "" : spEspecialidad.getSelectedItem().toString());
        c.setNombremedico(etMedico.getText().toString().trim());
        c.setLugar(etLugar.getText().toString().trim());
        c.setObservaciones(etNotas.getText().toString().trim());
        if (esNueva) {
            c.setMotivo("");
            c.setEstado("PENDIENTE");
        }

        final long usuario = idUsuario;
        AppExecutors.<Long>io(() -> {
            if (esNueva) {
                return repositorio.insertar(usuario, c);
            }
            return (long) repositorio.actualizar(usuario, c);
        }, resultado -> {
            if (isFinishing() || isDestroyed()) {
                return;
            }
            if (resultado == null || resultado <= 0) {
                Toast.makeText(this, R.string.error_generico, Toast.LENGTH_SHORT).show();
                return;
            }
            Toast.makeText(this, esNueva ? R.string.cita_guardada : R.string.cita_actualizada,
                    Toast.LENGTH_SHORT).show();
            setResult(RESULT_OK);
            finish();
        });
    }

    @Override
    public void onFechaHora(int anio, int mes, int dia, int hora, int minuto) {
        fechaHora = FechaUtil.aMillis(anio, mes, dia, hora, minuto);
        mostrarFecha();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putLong(ESTADO_FECHA, fechaHora);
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
