package modelo;

import java.util.Date;

public class Diagnostico {

    private String descripcion;
    private Date fechaRegistro;

    public Diagnostico(String descripcion) {
        registrar(descripcion);
    }

    /** Se usa al cargar desde archivo, conservando la fecha original. */
    public Diagnostico(String descripcion, Date fechaRegistro) {
        this.descripcion = descripcion;
        this.fechaRegistro = fechaRegistro;
    }

    public void registrar(String descripcion) {
        this.descripcion = descripcion;
        this.fechaRegistro = new Date();
    }

    public String consultar() {
        return descripcion;
    }

    public void actualizar(String descripcion) {
        registrar(descripcion);
    }

    public String getDescripcion() { return descripcion; }
    public Date getFechaRegistro() { return fechaRegistro; }
}
