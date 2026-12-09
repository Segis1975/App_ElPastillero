package es.ies.claudiomoyano.dam2.elpastillero.clases;

/** Alerta de la aplicación (tabla {@code alerta}). */
public class Alerta {

    public long id;
    public long idUsuario;
    public long idMedicamento;
    private String tipo;
    private String mensaje;
    private String fechahora;
    private String leida;

    public Alerta() {
    }

    public Alerta(String tipo, String mensaje, String fechahora) {
        this.tipo = tipo;
        this.mensaje = mensaje;
        this.fechahora = fechahora;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public String getMensaje() {
        return mensaje;
    }

    public void setMensaje(String mensaje) {
        this.mensaje = mensaje;
    }

    public String getFechahora() {
        return fechahora;
    }

    public void setFechahora(String fechahora) {
        this.fechahora = fechahora;
    }

    public String getLeida() {
        return leida;
    }

    public void setLeida(String leida) {
        this.leida = leida;
    }
}
