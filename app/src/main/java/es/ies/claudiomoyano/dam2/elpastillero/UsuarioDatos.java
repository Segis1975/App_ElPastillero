package es.ies.claudiomoyano.dam2.elpastillero;

import android.os.Bundle;
import android.view.MenuItem;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import java.util.Objects;

import es.ies.claudiomoyano.dam2.elpastillero.clases.Usuario;
import es.ies.claudiomoyano.dam2.elpastillero.db.UsuarioReposity;

public class UsuarioDatos extends AppCompatActivity {


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_usuario);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        //comproeba que el Objeto getSupportActionBar no sea nulo
        Objects.requireNonNull(getSupportActionBar()).setDisplayShowHomeEnabled(true);
        setTitle("Usuario");
        Usuario datosUsu = new Usuario();
        UsuarioReposity usurepo = new UsuarioReposity(this);
        long idUsuario  = getIntent().getLongExtra("id", -1);
        if (idUsuario <= 0) {
            idUsuario = getIntent().getLongExtra("idUsuario", -1);
        }
        if (idUsuario <= 0) {
            idUsuario = Sesion.id(this);
        }

        datosUsu = usurepo.buscarUsuario(idUsuario);
        TextView nombre = findViewById(R.id.nombre);
        EditText dni = findViewById(R.id.dni);
        EditText direccion = findViewById(R.id.direccion);
        EditText localidad = findViewById(R.id.localidad);
        EditText codigopostal = findViewById(R.id.codigopostal);
        EditText provincia = findViewById(R.id.provincia);
        EditText telefono = findViewById(R.id.telefono);
        TextView email = findViewById(R.id.email);
        nombre.setText(datosUsu.getNombre());
        dni.setText(datosUsu.getDNI());
        direccion.setText(datosUsu.getDomicilio());
        codigopostal.setText(datosUsu.getCodigopostal());
        localidad.setText(datosUsu.getLocalidad());
        provincia.setText(datosUsu.getProvincia());
        telefono.setText(datosUsu.getTelefono());
        email.setText(datosUsu.getEmail());
        Button guardar = findViewById(R.id.guardar);
        Button cancelar = findViewById(R.id.cancelar);
        final long idFinal = idUsuario;
        guardar.setOnClickListener(v-> {
            Usuario umod = new Usuario(nombre.getText().toString(), dni.getText().toString(),
                            direccion.getText().toString(), localidad.getText().toString(), codigopostal.getText().toString(),
                            provincia.getText().toString(), telefono.getText().toString(), email.getText().toString());
            usurepo.actualizarUsuario(idFinal, umod);
            finish();
        });
        cancelar.setOnClickListener(v -> {
            finish();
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