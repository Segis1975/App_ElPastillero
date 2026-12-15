package es.ies.claudiomoyano.dam2.elpastillero;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.widget.Toolbar;
import androidx.drawerlayout.widget.DrawerLayout;

import com.google.android.material.navigation.NavigationView;

import java.util.List;

import es.ies.claudiomoyano.dam2.elpastillero.clases.Medicamento;
import es.ies.claudiomoyano.dam2.elpastillero.db.MedicamentoReposity;
import es.ies.claudiomoyano.dam2.elpastillero.db.TomaReposity;
import es.ies.claudiomoyano.dam2.elpastillero.db.UsuarioReposity;

/**
 * Pantalla principal con menú lateral. Muestra un resumen de la medicación y
 * sirve de punto de navegación para el resto de pantallas.
 */
public class MainActivity extends BaseActivity {

    private long idUsuario = -1;
    private MedicamentoReposity medicamentoReposity;
    private TomaReposity tomaReposity;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        idUsuario = resolverIdUsuario();
        RecordatorioTomas.crearCanal(this);
        pedirPermisoNotificaciones();

        DrawerLayout drawerLayout = findViewById(R.id.drawerLayout);
        NavigationView navigationView = findViewById(R.id.navView);
        Toolbar toolbar = findViewById(R.id.toolbar);
        TextView saludo = findViewById(R.id.txtSaludo);
        Button medicamentos = findViewById(R.id.btnIrMedicamentos);
        Button tomas = findViewById(R.id.btnIrTomas);
        Button citas = findViewById(R.id.btnIrCitas);
        Button temperatura = findViewById(R.id.btnTemperatura);
        Notificaciones.crearCanal(this);
        UsuarioReposity usuarioReposity = new UsuarioReposity(this);
        medicamentoReposity = new MedicamentoReposity(this);
        tomaReposity = new TomaReposity(this);

        String nombre = usuarioReposity.buscarnombre((int) idUsuario);
        if (nombre == null || nombre.trim().isEmpty()) {
            nombre = Sesion.nombre(this);
        }
        saludo.setText(getString(R.string.bienvenida_usuario, nombre));

        // Mostrar el botón de menú
        setSupportActionBar(toolbar);
        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                this, drawerLayout, toolbar, R.string.abrir_menu, R.string.cerrar_menu);
        drawerLayout.addDrawerListener(toggle);
        toggle.syncState();
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(false);
            getSupportActionBar().setTitle(R.string.app_name);
        }

        medicamentos.setOnClickListener(v -> abrirMedicamentos());
        tomas.setOnClickListener(v -> abrirTomas());
        citas.setOnClickListener(v -> abrirCitas());
        temperatura.setOnClickListener(v ->abrirTiempo());

        navigationView.setNavigationItemSelectedListener(item -> {
            int id = item.getItemId();

            if (id == R.id.nav_inicio) {
                cargarResumen();
            } else if (id == R.id.nav_usuario) {
                abrirUsuario();
            } else if (id == R.id.nav_contacto) {
                abrirContacto();
            } else if (id == R.id.nav_medicamentos) {
                abrirMedicamentos();
            } else if (id == R.id.nav_citas) {
                abrirCitas();
            } else if (id == R.id.nav_tomas) {
                abrirTomas();
            } else if (id == R.id.nav_favoritos) {
                abrirFavoritos();
            } else if (id == R.id.nav_ajustes) {
                startActivity(new Intent(this, AjustesActivity.class));
            } else if (id == R.id.nav_acerca) {
                startActivity(new Intent(this, AcercaDeActivity.class));
            }

            drawerLayout.closeDrawers();
            return true;
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        cargarResumen();
        reprogramar();
    }

    /**
     * Pide permiso de notificaciones en Android 13 y posteriores.
     */
    private void pedirPermisoNotificaciones() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 100);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 100 && grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            reprogramar();
        }
    }

    /**
     * Recalcula las alarmas de las tomas pendientes del usuario.
     */
    private void reprogramar() {
        final long usuario = idUsuario;
        AppExecutors.io(() ->
                RecordatorioTomas.reprogramar(getApplicationContext(), usuario));
    }

    private long resolverIdUsuario() {
        long id = Sesion.id(this);
        if (id <= 0) {
            id = getIntent().getLongExtra("id", -1);
        }
        if (id <= 0) {
            id = getIntent().getLongExtra("idUsuario", -1);
        }
        return id;
    }

    private void cargarResumen() {
        final long usuario = idUsuario;
        AppExecutors.io(() -> {
            Resumen resumen = new Resumen();
            if (usuario > 0) {
                List<Medicamento> lista = medicamentoReposity.todos(usuario);
                resumen.medicamentos = lista.size();
                for (Medicamento m : lista) {
                    resumen.stockTotal += m.stock;
                    if (m.stockBajo()) {
                        resumen.stockBajo++;
                    }
                }
                resumen.tomasPendientes = tomaReposity.contarPendientes(usuario);
            }
            return resumen;
        }, resumen -> {
            if (resumen == null || isFinishing() || isDestroyed()) {
                return;
            }
            TextView numMedicamentos = findViewById(R.id.txtNumMedicamentos);
            TextView numStockBajo = findViewById(R.id.txtNumStockBajo);
            TextView numTomas = findViewById(R.id.txtNumTomas);
            TextView txtStock = findViewById(R.id.txtStock);
            ProgressBar pbStock = findViewById(R.id.pbStock);

            numMedicamentos.setText(String.valueOf(resumen.medicamentos));
            numStockBajo.setText(String.valueOf(resumen.stockBajo));
            numTomas.setText(String.valueOf(resumen.tomasPendientes));
            txtStock.setText(getString(R.string.med_unidades, resumen.stockTotal));
            pbStock.setProgress(Math.min(100, Math.max(0, resumen.stockTotal)));
        });
    }

    private void abrirMedicamentos() {
        Intent intent = new Intent(this, MedicamentoListActivity.class);
        intent.putExtra("idUsuario", idUsuario);
        startActivity(intent);
    }

    private void abrirFavoritos() {
        Intent intent = new Intent(this, MedicamentoListActivity.class);
        intent.putExtra("idUsuario", idUsuario);
        intent.putExtra(MedicamentoListActivity.EXTRA_FAVORITOS, true);
        startActivity(intent);
    }

    private void abrirTomas() {
        Intent intent = new Intent(this, TomaListActivity.class);
        intent.putExtra("idUsuario", idUsuario);
        startActivity(intent);
    }

    private void abrirCitas() {
        Intent intent = new Intent(this, CitaListActivity.class);
        intent.putExtra("idUsuario", idUsuario);
        startActivity(intent);
    }

    private void abrirUsuario() {
        Intent intent = new Intent(this, UsuarioDatos.class);
        intent.putExtra("id", idUsuario);
        startActivity(intent);
    }

    private void abrirContacto() {
        Intent intent = new Intent(this, ContactoDatos.class);
        intent.putExtra("id", idUsuario);
        startActivity(intent);
    }

    public void abrirTiempo(){
        Intent intent = new Intent(this, ClimaActivity.class);
        intent.putExtra("id", idUsuario);
        startActivity(intent);
    }
    private static class Resumen {
        int medicamentos;
        int stockBajo;
        int tomasPendientes;
        int stockTotal;
    }
}
