package modelo;

import util.Validador;

public class ItemCotizacion {

    private final ItemCatalogo referencia;
    private final String descripcion;
    private int cantidad;
    private double precioUnitario;

    public ItemCotizacion(ItemCatalogo referencia, int cantidad) {
        // Se congelan el precio y la descripción al momento de cotizar
        this(referencia, cantidad, referencia.getPrecio(), referencia.getNombre());
    }

    public ItemCotizacion(ItemCatalogo referencia, int cantidad, double precioUnitario, String descripcion) {
        this.referencia = referencia;
        this.cantidad = cantidad;
        this.precioUnitario = precioUnitario;
        this.descripcion = descripcion;
    }

    public ItemCatalogo getReferencia() { return referencia; }
    public String getDescripcion() { return descripcion; }
    public int getCantidad() { return cantidad; }
    public double getPrecioUnitario() { return precioUnitario; }

    void setCantidad(int cantidad) { this.cantidad = cantidad; }

    public double calcularSubtotal() {
        return Validador.redondear(cantidad * precioUnitario);
    }
}
