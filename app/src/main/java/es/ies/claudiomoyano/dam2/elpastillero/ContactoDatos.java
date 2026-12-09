package es.ies.claudiomoyano.dam2.elpastillero;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.view.MenuItem;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.Objects;

import es.ies.claudiomoyano.dam2.elpastillero.clases.Contacto;
import es.ies.claudiomoyano.dam2.elpastillero.db.ContactoReposity;

/**
 * Datos del contacto de confianza del usuario. Si todavía no existe, el botón
 * de guardar crea uno nuevo; si ya existe, lo actualiza.
 */
public class ContactoDatos extends AppCompatActivity {

    private boolean nuevo;
    private long idUsuario;

    @SuppressLint("SetTextI18n")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_contacto);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        Objects.requireNonNull(getSupportActionBar()).setDisplayHomeAsUpEnabled(true);
        setTitle(R.string.contacto);

        ContactoReposity contactoReposity = new ContactoReposity(this);
        idUsuario = resolverIdUsuario();
        Contacto con = contactoReposity.buscarContacto(idUsuario);

        EditText nombre = findViewById(R.id.nombre);
        EditText telefono = findViewById(R.id.telefono);
        EditText email = findViewById(R.id.email);
        CheckBox notis = findViewById(R.id.notificacion);
        Button guardar = findViewById(R.id.guardar);
        Button cancelar = findViewById(R.id.cancelar);

        nuevo = con == null;
        if (nuevo) {
            con = new Contacto();
            guardar.setText(R.string.cont_guardar_cambios);
        } else {
            nombre.setText(con.getNombre());
            telefono.setText(con.getTelefono());
            email.setText(con.getEmail());
            notis.setChecked(con.getRecibeAlertas() == 1);
        }

        final Contacto contacto = con;
        guardar.setOnClickListener(v -> {
            contacto.setNombre(nombre.getText().toString().trim());
            contacto.setTelefono(telefono.getText().toString().trim());
            contacto.setEmail(email.getText().toString().trim());
            contacto.setRecibeAlertas(notis.isChecked() ? 1 : 0);

            if (idUsuario <= 0) {
                Toast.makeText(this, R.string.error_generico, Toast.LENGTH_SHORT).show();
                return;
            }

            if (nuevo) {
                long n = contactoReposity.insertarContacto(idUsuario, contacto);
                if (n > 0) {
                    Toast.makeText(this, R.string.guardado_ok, Toast.LENGTH_SHORT).show();
                }
                finish();
            } else {
                int n = contactoReposity.modificarContacto(idUsuario, contacto);
                if (n > 0) {
                    Toast.makeText(this, R.string.guardado_ok, Toast.LENGTH_SHORT).show();
                }
                finish();
            }
        });
        cancelar.setOnClickListener(v -> finish());
    }

    private long resolverIdUsuario() {
        long id = getIntent().getLongExtra("id", -1);
        if (id <= 0) {
            id = getIntent().getLongExtra("idUsuario", -1);
        }
        if (id <= 0) {
            id = Sesion.id(this);
        }
        return id;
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
