package es.ies.claudiomoyano.dam2.elpastillero.clases;

public class Tiempo {
    private String localidad;
    private String fechaHora;
    private double temperatura;
    private double sensacionTermica;
    private int humedad;
    private int probabilidadLluvia;
    private double precipitacion;
    private int codigoTiempo;
    private double viento;

    public Tiempo(String localidad, String fechaHora, double temperatura, double sensacionTermica, int humedad, int probabilidadLluvia, double precipitacion, int codigoTiempo, double viento) {
        this.localidad = localidad;
        this.fechaHora = fechaHora;
        this.temperatura = temperatura;
        this.sensacionTermica = sensacionTermica;
        this.humedad = humedad;
        this.probabilidadLluvia = probabilidadLluvia;
        this.precipitacion = precipitacion;
        this.codigoTiempo = codigoTiempo;
        this.viento = viento;
    }

    public String getLocalidad() {
        return localidad;
    }

    public void setLocalidad(String localidad) {
        this.localidad = localidad;
    }

    public String getFechaHora() {
        return fechaHora;
    }

    public void setFechaHora(String fechaHora) {
        this.fechaHora = fechaHora;
    }

    public double getTemperatura() {
        return temperatura;
    }

    public void setTemperatura(double temperatura) {
        this.temperatura = temperatura;
    }

    public double getSensacionTermica() {
        return sensacionTermica;
    }

    public void setSensacionTermica(double sensacionTermica) {
        this.sensacionTermica = sensacionTermica;
    }

    public int getHumedad() {
        return humedad;
    }

    public void setHumedad(int humedad) {
        this.humedad = humedad;
    }

    public int getProbabilidadLluvia() {
        return probabilidadLluvia;
    }

    public void setProbabilidadLluvia(int probabilidadLluvia) {
        this.probabilidadLluvia = probabilidadLluvia;
    }

    public double getPrecipitacion() {
        return precipitacion;
    }

    public void setPrecipitacion(double precipitacion) {
        this.precipitacion = precipitacion;
    }

    public int getCodigoTiempo() {
        return codigoTiempo;
    }

    public void setCodigoTiempo(int codigoTiempo) {
        this.codigoTiempo = codigoTiempo;
    }

    public double getViento() {
        return viento;
    }

    public void setViento(double viento) {
        this.viento = viento;
    }
}
