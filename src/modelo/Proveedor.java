package modelo;

public class Proveedor extends Entidad {

    private final String ruc;
    private String razonSocial;
    private String contacto;
    private String telefono;
    private String correo;
    private String direccion;

    public Proveedor(String ruc, String razonSocial, String contacto, String telefono, String correo,
            String direccion) {
        this.ruc = ruc;
        this.razonSocial = razonSocial;
        this.contacto = contacto;
        this.telefono = telefono;
        this.correo = correo;
        this.direccion = direccion;
    }

    @Override
    public String getClave() { return ruc; }

    public String getRuc() { return ruc; }
    public String getRazonSocial() { return razonSocial; }
    public String getContacto() { return contacto; }
    public String getTelefono() { return telefono; }
    public String getCorreo() { return correo; }
    public String getDireccion() { return direccion; }

    public void setRazonSocial(String razonSocial) { this.razonSocial = razonSocial; }
    public void setContacto(String contacto) { this.contacto = contacto; }
    public void setTelefono(String telefono) { this.telefono = telefono; }
    public void setCorreo(String correo) { this.correo = correo; }
    public void setDireccion(String direccion) { this.direccion = direccion; }

    @Override
    public String toString() { return razonSocial + " (" + ruc + ")"; }
}
