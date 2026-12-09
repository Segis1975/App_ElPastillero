package es.ies.claudiomoyano.dam2.elpastillero.clases;

public class Medicamento {
    public long id;

    public String nombre;
    public String principioActivo;
    public String dosis;
    public int unidadesPorToma;
    public int stock;
    public int stockMinimo;
    public int frecuenciaHoras;
    public String tipo;
    public String presentacion;
    public boolean favorito;
    public int valoracion;
    public String estado;
    public String notas;
    public long fechaInicio;
    public boolean recordatorio;
    public long creado;

    public Medicamento() {
    }

    /** Devuelve true cuando el stock está en el mínimo o por debajo. */
    public boolean stockBajo() {
        return stock <= stockMinimo;
    }

    public Medicamento(String nombre, String principioActivo, String dosis, int unidadesPorToma, int stock, int stockMinimo, int frecuenciaHoras, String tipo, String presentacion, boolean favorito, int valoracion, String estado, String notas, long fechaInicio, boolean recordatorio, long creado) {
        this.nombre = nombre;
        this.principioActivo = principioActivo;
        this.dosis = dosis;
        this.unidadesPorToma = unidadesPorToma;
        this.stock = stock;
        this.stockMinimo = stockMinimo;
        this.frecuenciaHoras = frecuenciaHoras;
        this.tipo = tipo;
        this.presentacion = presentacion;
        this.favorito = favorito;
        this.valoracion = valoracion;
        this.estado = estado;
        this.notas = notas;
        this.fechaInicio = fechaInicio;
        this.recordatorio = recordatorio;
        this.creado = creado;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getPrincipioActivo() {
        return principioActivo;
    }

    public void setPrincipioActivo(String principioActivo) {
        this.principioActivo = principioActivo;
    }

    public String getDosis() {
        return dosis;
    }

    public void setDosis(String dosis) {
        this.dosis = dosis;
    }

    public int getUnidadesPorToma() {
        return unidadesPorToma;
    }

    public void setUnidadesPorToma(int unidadesPorToma) {
        this.unidadesPorToma = unidadesPorToma;
    }

    public int getStock() {
        return stock;
    }

    public void setStock(int stock) {
        this.stock = stock;
    }

    public int getStockMinimo() {
        return stockMinimo;
    }

    public void setStockMinimo(int stockMinimo) {
        this.stockMinimo = stockMinimo;
    }

    public int getFrecuenciaHoras() {
        return frecuenciaHoras;
    }

    public void setFrecuenciaHoras(int frecuenciaHoras) {
        this.frecuenciaHoras = frecuenciaHoras;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public String getPresentacion() {
        return presentacion;
    }

    public void setPresentacion(String presentacion) {
        this.presentacion = presentacion;
    }

    public boolean getFavorito() {
        return favorito;
    }

    public void setFavorito(boolean favorito) {
        this.favorito = favorito;
    }

    public int getValoracion() {
        return valoracion;
    }

    public void setValoracion(int valoracion) {
        this.valoracion = valoracion;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public String getNotas() {
        return notas;
    }

    public void setNotas(String notas) {
        this.notas = notas;
    }

    public long getFechaInicio() {
        return fechaInicio;
    }

    public void setFechaInicio(long fechaInicio) {
        this.fechaInicio = fechaInicio;
    }

    public boolean getRecordatorio() {
        return recordatorio;
    }

    public void setRecordatorio(boolean recordatorio) {
        this.recordatorio = recordatorio;
    }

    public long getCreado() {
        return creado;
    }

    public void setCreado(long creado) {
        this.creado = creado;
    }
}
