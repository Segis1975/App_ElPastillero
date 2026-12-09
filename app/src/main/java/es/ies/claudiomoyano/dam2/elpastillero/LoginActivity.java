package es.ies.claudiomoyano.dam2.elpastillero;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import es.ies.claudiomoyano.dam2.elpastillero.clases.Usuario;
import es.ies.claudiomoyano.dam2.elpastillero.db.UsuarioReposity;

/**
 * Pantalla de entrada. Valida el correo y la contraseña contra la tabla de
 * usuarios de SQLite y guarda la sesión para el resto de pantallas.
 */
public class LoginActivity extends BaseActivity {

    private UsuarioReposity usuarioReposity;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        if (Sesion.activa(this) && Sesion.recordar(this)) {
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }

        usuarioReposity = new UsuarioReposity(this);

        EditText etEmail = findViewById(R.id.etEmail);
        EditText etPassword = findViewById(R.id.etPassword);
        CheckBox chRecordar = findViewById(R.id.chkRecordar);
        Button btnLogin = findViewById(R.id.btnLogin);
        TextView txtRegistro = findViewById(R.id.txtRegistro);
        TextView txtDemo = findViewById(R.id.txtDemo);

        if (txtDemo != null) {
            txtDemo.setOnClickListener(v -> {
                etEmail.setText(getString(R.string.demo_email));
                etPassword.setText(getString(R.string.demo_password));
            });
        }

        txtRegistro.setOnClickListener(v -> mostrarRegistro());

        btnLogin.setOnClickListener(v -> {
            String email = etEmail.getText().toString().trim();
            String password = etPassword.getText().toString().trim();

            if (TextUtils.isEmpty(email) || TextUtils.isEmpty(password)) {
                Toast.makeText(this, R.string.error_campos, Toast.LENGTH_SHORT).show();
                return;
            }
            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                Toast.makeText(this, R.string.error_email, Toast.LENGTH_SHORT).show();
                return;
            }

            int id = usuarioReposity.buscarEntrada(email, password);
            if (id <= 0) {
                Toast.makeText(this, R.string.error_credenciales, Toast.LENGTH_SHORT).show();
                return;
            }

            boolean recordar = chRecordar.isChecked();
            if (recordar) {
                usuarioReposity.ponerLogado(email, password);
            }
            Usuario usuario = usuarioReposity.buscarUsuario(id);
            String nombre = usuario == null ? "" : usuario.getNombre();
            Sesion.guardar(this, id, nombre, email, recordar);

            Intent intent = new Intent(this, MainActivity.class);
            intent.putExtra("id", id);
            intent.putExtra("email", email);
            startActivity(intent);
            finish();
        });
    }

    private void mostrarRegistro() {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_usuario, null);
        EditText nombre = dialogView.findViewById(R.id.nombre);
        EditText email = dialogView.findViewById(R.id.email);
        EditText password = dialogView.findViewById(R.id.password);

        AlertDialog dialogo = new AlertDialog.Builder(this)
                .setTitle(R.string.registro_titulo)
                .setView(dialogView)
                .setNegativeButton(R.string.cancelar, null)
                .setPositiveButton(R.string.btn_registrar, null)
                .create();

        dialogo.setOnShowListener(d -> dialogo.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    String n = nombre.getText().toString().trim();
                    String e = email.getText().toString().trim();
                    String p = password.getText().toString().trim();

                    if (n.isEmpty() || e.isEmpty() || p.isEmpty()) {
                        Toast.makeText(this, R.string.error_campos, Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (!Patterns.EMAIL_ADDRESS.matcher(e).matches()) {
                        Toast.makeText(this, R.string.error_email, Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (p.length() < 4) {
                        Toast.makeText(this, R.string.error_password_corta, Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (usuarioReposity.existeEmail(e)) {
                        Toast.makeText(this, R.string.error_email_existe, Toast.LENGTH_SHORT).show();
                        return;
                    }

                    long insertado = usuarioReposity.insertar(new Usuario(n, e, p));
                    if (insertado > 0) {
                        Toast.makeText(this, R.string.registro_ok, Toast.LENGTH_SHORT).show();
                        dialogo.dismiss();
                    } else {
                        Toast.makeText(this, R.string.error_generico, Toast.LENGTH_SHORT).show();
                    }
                }));

        dialogo.show();
    }
}
