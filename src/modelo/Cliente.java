package modelo;

import java.util.Date;

public class Cliente extends Entidad {

    private final String documento;
    private TipoDocumento tipoDocumento;
    private String nombres;
    private String telefono;
    private String correo;
    private String direccion;
    private Date fechaRegistro;

    public Cliente(TipoDocumento tipoDocumento, String documento, String nombres, String telefono,
            String correo, String direccion) {
        this.tipoDocumento = tipoDocumento;
        this.documento = documento;
        this.nombres = nombres;
        this.telefono = telefono;
        this.correo = correo;
        this.direccion = direccion;
        this.fechaRegistro = new Date();
    }

    @Override
    public String getClave() { return documento; }

    public String getDocumento() { return documento; }
    public TipoDocumento getTipoDocumento() { return tipoDocumento; }
    public String getNombres() { return nombres; }
    public String getTelefono() { return telefono; }
    public String getCorreo() { return correo; }
    public String getDireccion() { return direccion; }
    public Date getFechaRegistro() { return fechaRegistro; }

    public void setTipoDocumento(TipoDocumento tipoDocumento) { this.tipoDocumento = tipoDocumento; }
    public void setNombres(String nombres) { this.nombres = nombres; }
    public void setTelefono(String telefono) { this.telefono = telefono; }
    public void setCorreo(String correo) { this.correo = correo; }
    public void setDireccion(String direccion) { this.direccion = direccion; }
    public void setFechaRegistro(Date fechaRegistro) { this.fechaRegistro = fechaRegistro; }

    @Override
    public String toString() { return documento + " - " + nombres; }
}
