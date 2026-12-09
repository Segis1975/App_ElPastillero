package es.ies.claudiomoyano.dam2.elpastillero.clases;

/**
 * Resultado de unir una toma con su horario y su medicamento. Es lo que
 * consumen los adaptadores para pintar el listado de tomas.
 */
public class TomaDetalle {

    public Toma toma;
    public long idMedicamento;
    public String nombreMedicamento;
    public int cantidad;
    public long fechaHora;
    public boolean tomada;

    public TomaDetalle() {
    }

    public TomaDetalle(Toma toma, long idMedicamento, String nombreMedicamento,
                       int cantidad, long fechaHora) {
        this.toma = toma;
        this.idMedicamento = idMedicamento;
        this.nombreMedicamento = nombreMedicamento;
        this.cantidad = cantidad;
        this.fechaHora = fechaHora;
        this.tomada = toma != null && toma.isTomada();
    }
}
