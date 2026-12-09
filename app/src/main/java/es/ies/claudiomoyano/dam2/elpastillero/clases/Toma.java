package es.ies.claudiomoyano.dam2.elpastillero.clases;

/**
 * Toma registrada (tabla {@code toma}). Cada fila pertenece a un horario y
 * guarda la fecha, la hora prevista, la hora real y el estado de la toma.
 */
public class Toma {

    public long id;
    public long idHorario;
    public String fecha;        // yyyy-MM-dd
    public String horaPrevista; // HH:mm
    public String horaReal;     // HH:mm o null
    public String estado;       // PENDIENTE, TOMADA, OMITIDA
    public String observaciones;

    public Toma() {
    }

    public Toma(long idHorario, String fecha, String horaPrevista, String estado) {
        this.idHorario = idHorario;
        this.fecha = fecha;
        this.horaPrevista = horaPrevista;
        this.estado = estado;
    }

    public boolean isTomada() {
        return "TOMADA".equalsIgnoreCase(estado);
    }
}
