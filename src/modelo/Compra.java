package modelo;

import java.util.Date;
import util.Validador;

/** Ingreso de repuestos al almacén desde un proveedor. */
public class Compra implements Identificable {

    private final String numero;
    private final Date fecha;
    private final Proveedor proveedor;
    private final Repuesto repuesto;
    private final int cantidad;
    private final double costoUnitario;
    private final String documentoReferencia;
    private final String usuario;

    public Compra(String numero, Date fecha, Proveedor proveedor, Repuesto repuesto, int cantidad,
            double costoUnitario, String documentoReferencia, String usuario) {
        this.numero = numero;
        this.fecha = fecha;
        this.proveedor = proveedor;
        this.repuesto = repuesto;
        this.cantidad = cantidad;
        this.costoUnitario = costoUnitario;
        this.documentoReferencia = documentoReferencia;
        this.usuario = usuario;
    }

    @Override
    public String getClave() { return numero; }

    public String getNumero() { return numero; }
    public Date getFecha() { return fecha; }
    public Proveedor getProveedor() { return proveedor; }
    public Repuesto getRepuesto() { return repuesto; }
    public int getCantidad() { return cantidad; }
    public double getCostoUnitario() { return costoUnitario; }
    public String getDocumentoReferencia() { return documentoReferencia; }
    public String getUsuario() { return usuario; }

    public double getTotal() {
        return Validador.redondear(cantidad * costoUnitario);
    }
}
