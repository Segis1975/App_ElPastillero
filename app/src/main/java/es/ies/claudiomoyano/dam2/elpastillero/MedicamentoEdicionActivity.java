package es.ies.claudiomoyano.dam2.elpastillero;

import android.Manifest;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;

import android.widget.RatingBar;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.RequiresPermission;

import com.google.android.material.switchmaterial.SwitchMaterial;

import es.ies.claudiomoyano.dam2.elpastillero.clases.Medicamento;
import es.ies.claudiomoyano.dam2.elpastillero.db.MedicamentoReposity;
import es.ies.claudiomoyano.dam2.elpastillero.dialog.DialogFechaHora;

/**
 * Formulario de alta y edición de medicamentos. Usa componentes básicos y
 * avanzados (Switch, SeekBar, RatingBar, RadioGroup) y spinners dependientes.
 */
public class MedicamentoEdicionActivity extends BaseActivity
        implements DialogFechaHora.OnFechaHoraListener {

    public static final String EXTRA_ID = "extra_id_medicamento";
    private static final String ESTADO_FECHA = "estado_fecha";
    private static final String ESTADO_TIPO = "estado_tipo";
    private static final String ESTADO_PRESENTACION = "estado_presentacion";

    private MedicamentoReposity medicamentoReposity;
    private long id = -1;
    private long idUsuario;
    private Medicamento medicamento;
    private long fechaMillis = System.currentTimeMillis();
    private String presentacionPendiente;

    private EditText etNombre;
    private EditText etPrincipio;
    private EditText etDosis;
    private EditText etStock;
    private EditText etStockMinimo;
    private EditText etFrecuencia;
    private EditText etNotas;
    private SeekBar seekUnidades;
    private TextView txtUnidades;
    private TextView txtFechaInicio;
    private TextView txtTituloForm;
    private Spinner spTipo;
    private Spinner spPresentacion;
    private RadioButton rbActivo;
    private RadioButton rbPausado;
    private RadioButton rbFinalizado;
    private SwitchMaterial swRecordatorio;
    private SwitchMaterial swFavorito;
    private RatingBar ratingValoracion;

    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_medicamento_edicion);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        id = getIntent().getLongExtra(EXTRA_ID, -1);
        idUsuario = resolverIdUsuario();

        medicamentoReposity = new MedicamentoReposity(this);

        enlazarVistas();
        configurarSpinners();
        configurarSeekBar();

        if (savedInstanceState != null) {
            fechaMillis = savedInstanceState.getLong(ESTADO_FECHA, System.currentTimeMillis());
            restaurarSpinners(savedInstanceState);
        }
        txtFechaInicio.setText(FechaUtil.fechaHora(fechaMillis));

        if (id > 0) {
            txtTituloForm.setText(R.string.form_editar);
            cargar(savedInstanceState == null);
        } else {
            txtTituloForm.setText(R.string.form_nuevo);
        }

        Button btnFecha = findViewById(R.id.btnFechaInicio);
        btnFecha.setOnClickListener(v -> DialogFechaHora
                .newInstance(fechaMillis)
                .show(getSupportFragmentManager(), "fecha_inicio"));

        findViewById(R.id.btnGuardar).setOnClickListener(v -> guardar());
        findViewById(R.id.btnCancelarForm).setOnClickListener(v -> finish());
    }

    private void enlazarVistas() {
        etNombre = findViewById(R.id.etNombre);
        etPrincipio = findViewById(R.id.etPrincipio);
        etDosis = findViewById(R.id.etDosis);
        etStock = findViewById(R.id.etStock);
        etStockMinimo = findViewById(R.id.etStockMinimo);
        etFrecuencia = findViewById(R.id.etFrecuencia);
        etNotas = findViewById(R.id.etNotas);
        seekUnidades = findViewById(R.id.seekUnidades);
        txtUnidades = findViewById(R.id.txtUnidades);
        txtFechaInicio = findViewById(R.id.txtFechaInicio);
        txtTituloForm = findViewById(R.id.txtTituloForm);
        spTipo = findViewById(R.id.spTipo);
        spPresentacion = findViewById(R.id.spPresentacion);
        rbActivo = findViewById(R.id.rbActivo);
        rbPausado = findViewById(R.id.rbPausado);
        rbFinalizado = findViewById(R.id.rbFinalizado);
        swRecordatorio = findViewById(R.id.swRecordatorio);
        swFavorito = findViewById(R.id.swFavorito);
        ratingValoracion = findViewById(R.id.ratingValoracion);
    }
    private void configurarSpinners() {
        ArrayAdapter<CharSequence> adapterTipo = ArrayAdapter.createFromResource(
                this, R.array.tipos, android.R.layout.simple_spinner_item);
        adapterTipo.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spTipo.setAdapter(adapterTipo);

        actualizarPresentaciones(0);
        spTipo.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                actualizarPresentaciones(position);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void configurarSeekBar() {
        seekUnidades.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                txtUnidades.setText(getString(R.string.form_unidades, progress + 1));
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });
        seekUnidades.setProgress(0);
        txtUnidades.setText(getString(R.string.form_unidades, 1));
    }

    /** Carga el spinner de presentaciones según el tipo elegido (spinners encadenados). */
    private void actualizarPresentaciones(int posicionTipo) {
        // Se conserva la presentación que ya estaba elegida (o la que llega al
        // cargar un medicamento) para que el cambio de tipo no la pierda.
        String seleccionada = presentacionPendiente;
        if (seleccionada == null && spPresentacion.getSelectedItem() != null) {
            seleccionada = spPresentacion.getSelectedItem().toString();
        }
        presentacionPendiente = null;

        int array;
        if (posicionTipo == 1) {
            array = R.array.presentaciones_jarabe;
        } else if (posicionTipo == 2) {
            array = R.array.presentaciones_inyeccion;
        } else {
            array = R.array.presentaciones_pastilla;
        }
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                this, array, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spPresentacion.setAdapter(adapter);

        if (seleccionada != null) {
            int posicion = adapter.getPosition(seleccionada);
            if (posicion >= 0) {
                spPresentacion.setSelection(posicion);
            }
        }
    }

    /**
     * Reaplica el tipo y la presentación tras un giro de pantalla. Se usa
     * {@code post()} para ejecutarlo cuando Android ya ha restaurado las vistas.
     */
    private void restaurarSpinners(Bundle estado) {
        final int posicionTipo = estado.getInt(ESTADO_TIPO, 0);
        final String presentacion = estado.getString(ESTADO_PRESENTACION);
        spTipo.post(() -> {
            spTipo.setSelection(posicionTipo);
            presentacionPendiente = presentacion;
            actualizarPresentaciones(posicionTipo);
        });
    }

    /**
     * Obtiene el usuario con el que se está trabajando. Lo normal es que llegue
     * por el Intent (idUsuario o id); si no, se intenta recuperar de la sesión.
     */
    private long resolverIdUsuario() {
        long id = getIntent().getLongExtra("idUsuario", -1);
        if (id <= 0) {
            id = getIntent().getLongExtra("id", -1);
        }
        if (id <= 0) {
            id = Sesion.id(this);
        }
        return id;
    }

    private void cargar(boolean aplicar) {
        AppExecutors.io(() -> medicamentoReposity.porId(id), m -> {
            if (m == null || isFinishing() || isDestroyed()) {
                return;
            }
            medicamento = m;
            if (aplicar) {
                mostrar(m);
            }
        });
    }

    private void mostrar(Medicamento m) {
        etNombre.setText(m.nombre);
        etPrincipio.setText(m.principioActivo);
        etDosis.setText(m.dosis);
        etStock.setText(String.valueOf(m.stock));
        etStockMinimo.setText(String.valueOf(m.stockMinimo));
        etFrecuencia.setText(String.valueOf(m.frecuenciaHoras));
        etNotas.setText(m.notas);

        int unidades = Math.max(1, m.unidadesPorToma);
        seekUnidades.setProgress(unidades - 1);
        txtUnidades.setText(getString(R.string.form_unidades, unidades));

        if ("pausado".equals(m.estado)) {
            rbPausado.setChecked(true);
        } else if ("finalizado".equals(m.estado)) {
            rbFinalizado.setChecked(true);
        } else {
            rbActivo.setChecked(true);
        }

        swRecordatorio.setChecked(m.recordatorio);
        swFavorito.setChecked(m.favorito);
        ratingValoracion.setRating(m.valoracion);

        fechaMillis = m.fechaInicio;
        txtFechaInicio.setText(FechaUtil.fechaHora(fechaMillis));

        // Se desengancha el listener para que al seleccionar el tipo no se
        // pierda la presentación guardada del medicamento.
        spTipo.setOnItemSelectedListener(null);
        int posicionTipo = posicionTipo(m.tipo);
        spTipo.setSelection(posicionTipo);
        presentacionPendiente = m.presentacion;
        actualizarPresentaciones(posicionTipo);
        spTipo.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                actualizarPresentaciones(position);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private int posicionTipo(String tipo) {
        if ("jarabe".equals(tipo)) {
            return 1;
        }
        if ("inyeccion".equals(tipo)) {
            return 2;
        }
        return 0;
    }

    private String claveTipo(int posicion) {
        if (posicion == 1) {
            return "jarabe";
        }
        if (posicion == 2) {
            return "inyeccion";
        }
        return "pastilla";
    }

    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    private void guardar() {
        String nombre = etNombre.getText().toString().trim();
        if (TextUtils.isEmpty(nombre)) {
            Toast.makeText(this, R.string.form_nombre_obligatorio, Toast.LENGTH_SHORT).show();
            etNombre.requestFocus();
            return;
        }
        final boolean esNuevo = id <= 0;

        if (esNuevo && idUsuario <= 0) {
            Toast.makeText(this, R.string.form_error, Toast.LENGTH_SHORT).show();
            return;
        }
        if (!esNuevo && medicamento == null) {
            Toast.makeText(this, R.string.form_error, Toast.LENGTH_SHORT).show();
            return;
        }

        int stock;
        int stockMinimo;
        int frecuencia;
        try {
            stock = entero(etStock, 0);
            stockMinimo = entero(etStockMinimo, 0);
            frecuencia = entero(etFrecuencia, 8);
        } catch (NumberFormatException e) {
            Toast.makeText(this, R.string.form_numero_invalido, Toast.LENGTH_SHORT).show();
            return;
        }

        // Al editar se reutiliza el objeto cargado para conservar su id.
        final Medicamento m = esNuevo ? new Medicamento() : medicamento;
        m.setNombre(nombre);
        m.setPrincipioActivo(etPrincipio.getText().toString().trim());
        m.setDosis(etDosis.getText().toString().trim());
        m.setUnidadesPorToma(seekUnidades.getProgress() + 1);
        m.setStock(stock);
        m.setStockMinimo(stockMinimo);
        m.setFrecuenciaHoras(Math.max(1, frecuencia));
        m.setTipo(claveTipo(spTipo.getSelectedItemPosition()));
        m.setPresentacion(spPresentacion.getSelectedItem() == null
                ? "" : spPresentacion.getSelectedItem().toString());

        m.setEstado(rbPausado.isChecked() ? "pausado" : rbFinalizado.isChecked() ? "finalizado" : "activo");
        m.setRecordatorio(swRecordatorio.isChecked());
        m.setFavorito(swFavorito.isChecked());
        m.setValoracion((int) ratingValoracion.getRating());
        m.setNotas(etNotas.getText().toString().trim());
        m.setFechaInicio(fechaMillis);
        if (esNuevo) {
            m.setCreado(System.currentTimeMillis());
        }
        AppExecutors.io(() -> {
            if (esNuevo) {
                // insertar() devuelve el id generado (o -1 si falla); lo guardamos en el objeto.
                m.id = medicamentoReposity.insertar(idUsuario, m);
                return m.id;
            }
            // actualizar() devuelve las filas modificadas (0 si falla).
            return (long) medicamentoReposity.actualizar(m);
        }, filas -> {
            // AppExecutors ya ejecuta esto en el hilo principal (MAIN.post).
            if (isFinishing() || isDestroyed()) {
                return;
            }

            if (filas == null || filas <= 0) {
                Toast.makeText(this, R.string.form_error, Toast.LENGTH_SHORT).show();
                return;
            }

            // Avisos solo si el guardado ha ido bien.
            if (esNuevo) {
                Notificaciones.crearCanal(this);
                Notificaciones.medicamentoSinFoto(this, m.id, m.getNombre());
                if (m.getFavorito()) {
                    Notificaciones.medicamentoFavorito(this, m);
                }
            }

            Toast.makeText(this, esNuevo ? R.string.form_guardado : R.string.form_actualizado,
                    Toast.LENGTH_SHORT).show();
            setResult(RESULT_OK);
            finish();   // vuelve al activity anterior
        });
    }

    private int entero(EditText campo, int porDefecto) {
        String texto = campo.getText().toString().trim();
        if (texto.isEmpty()) {
            return porDefecto;
        }
        return Integer.parseInt(texto);
    }

    @Override
    public void onFechaHora(int anio, int mes, int dia, int hora, int minuto) {
        fechaMillis = FechaUtil.aMillis(anio, mes, dia, hora, minuto);
        txtFechaInicio.setText(FechaUtil.fechaHora(fechaMillis));
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putLong(ESTADO_FECHA, fechaMillis);
        outState.putInt(ESTADO_TIPO, spTipo.getSelectedItemPosition());
        Object presentacion = spPresentacion.getSelectedItem();
        outState.putString(ESTADO_PRESENTACION, presentacion == null ? null : presentacion.toString());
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
