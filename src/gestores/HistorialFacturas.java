package gestores;

import modelo.EstadoOrden;
import modelo.Factura;
import modelo.MetodoPago;
import modelo.OrdenTrabajo;
import util.ReglaNegocioException;

public class HistorialFacturas extends GestorArreglo<Factura> {

    public HistorialFacturas() {
        super(Factura[]::new);
    }

    public Factura emitir(OrdenTrabajo orden, MetodoPago metodo) {
        if (orden.getEstado() != EstadoOrden.FACTURADA) {
            throw new ReglaNegocioException("La orden debe estar en estado FACTURADA.");
        }
        if (buscarPorOrden(orden) != null) {
            throw new ReglaNegocioException("La orden " + orden.getCodigo() + " ya tiene comprobante.");
        }
        if (orden.getCantidadItems() == 0) {
            throw new ReglaNegocioException("La orden no tiene ítems para facturar.");
        }
        if (metodo == null || metodo == MetodoPago.NO_REGISTRADO) {
            throw new ReglaNegocioException("Seleccione el método de pago.");
        }
        Factura f = Factura.emitir(siguienteCodigo("FAC"), orden, metodo);
        agregar(f);
        return f;
    }

    public Factura buscarPorOrden(OrdenTrabajo orden) {
        Factura[] lista = filtrar(f -> f.getOrden() == orden);
        return lista.length == 0 ? null : lista[0];
    }
}
