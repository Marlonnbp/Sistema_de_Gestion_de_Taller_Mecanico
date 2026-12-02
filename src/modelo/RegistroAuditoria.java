package modelo;

import java.util.Date;

/** Una acción realizada por un usuario. Es inmutable: el registro de auditoría nunca se edita. */
public class RegistroAuditoria implements Identificable {

    private final String codigo;
    private final Date fecha;
    private final String usuario;
    private final String modulo;
    private final String detalle;

    public RegistroAuditoria(String codigo, Date fecha, String usuario, String modulo, String detalle) {
        this.codigo = codigo;
        this.fecha = fecha;
        this.usuario = usuario;
        this.modulo = modulo;
        this.detalle = detalle;
    }

    @Override
    public String getClave() { return codigo; }

    public String getCodigo() { return codigo; }
    public Date getFecha() { return fecha; }
    public String getUsuario() { return usuario; }
    public String getModulo() { return modulo; }
    public String getDetalle() { return detalle; }
}
