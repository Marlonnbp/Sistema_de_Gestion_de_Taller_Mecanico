package modelo;

import java.util.Date;

/** Comprobante emitido: es inmutable y conserva los datos del cliente y vehículo al emitirse. */
public class Factura implements Identificable {

    private final String numero;
    private final Date fechaEmision;
    private final double subtotal;
    private final double igv;
    private final double total;
    private final OrdenTrabajo orden;
    private final MetodoPago metodoPago;
    private final String documentoCliente;
    private final String nombreCliente;
    private final String descripcionVehiculo;

    public Factura(String numero, Date fechaEmision, double subtotal, double igv, double total, OrdenTrabajo orden,
            MetodoPago metodoPago, String documentoCliente, String nombreCliente, String descripcionVehiculo) {
        this.numero = numero;
        this.fechaEmision = fechaEmision;
        this.subtotal = subtotal;
        this.igv = igv;
        this.total = total;
        this.orden = orden;
        this.metodoPago = metodoPago;
        this.documentoCliente = documentoCliente;
        this.nombreCliente = nombreCliente;
        this.descripcionVehiculo = descripcionVehiculo;
    }

    public static Factura emitir(String numero, OrdenTrabajo orden, MetodoPago metodoPago) {
        return new Factura(numero, new Date(), orden.calcularSubtotal(), orden.calcularIGV(), orden.calcularTotal(),
                orden, metodoPago, orden.getCliente().getDocumento(), orden.getCliente().getNombres(),
                orden.getVehiculo().getDescripcion());
    }

    @Override
    public String getClave() { return numero; }

    public String getNumero() { return numero; }
    public Date getFechaEmision() { return fechaEmision; }
    public double getSubtotal() { return subtotal; }
    public double getIgv() { return igv; }
    public double getTotal() { return total; }
    public OrdenTrabajo getOrden() { return orden; }
    public MetodoPago getMetodoPago() { return metodoPago; }
    public String getDocumentoCliente() { return documentoCliente; }
    public String getNombreCliente() { return nombreCliente; }
    public String getDescripcionVehiculo() { return descripcionVehiculo; }
}
