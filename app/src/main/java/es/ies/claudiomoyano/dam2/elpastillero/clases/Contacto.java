package es.ies.claudiomoyano.dam2.elpastillero.clases;

public class Contacto {

    private String nombre;
    private String telefono;
    private String email;
    private int recibeAlertas;

    public Contacto(){}

    public Contacto(String nombre, String telefono, String email, int recibeAlertas) {
        this.nombre = nombre;
        this.telefono = telefono;
        this.email = email;
        this.recibeAlertas = recibeAlertas;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public int getRecibeAlertas() {
        return recibeAlertas;
    }

    public void setRecibeAlertas(int recibeAlertas) {
        this.recibeAlertas = recibeAlertas;
    }
}
