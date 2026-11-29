package gestores;

import java.util.Date;
import modelo.Compra;
import modelo.Proveedor;
import modelo.Repuesto;
import util.ReglaNegocioException;
import util.Validador;

public class GestorCompras extends GestorArreglo<Compra> {

    public GestorCompras() {
        super(Compra[]::new);
    }

    /** Registra la compra, aumenta el stock y actualiza el último costo del repuesto. */
    public Compra registrar(Proveedor proveedor, Repuesto repuesto, String cantidad, String costo,
            String documento, String usuario) {
        if (proveedor == null || !proveedor.isActivo()) {
            throw new ReglaNegocioException("Seleccione un proveedor activo.");
        }
        if (repuesto == null || !repuesto.isActivo()) {
            throw new ReglaNegocioException("Seleccione un repuesto activo.");
        }
        int unidades = Validador.entero(cantidad, "Cantidad", 1, 100_000);
        double costoUnitario = Validador.monto(costo, "Costo unitario");
        if (costoUnitario <= 0) {
            throw new ReglaNegocioException("El costo unitario debe ser mayor que cero.");
        }
        Compra c = new Compra(siguienteCodigo("COM"), new Date(), proveedor, repuesto, unidades, costoUnitario,
                Validador.requerido(documento, "N° de guía o factura"), usuario);
        agregar(c);
        repuesto.reponerStock(unidades);
        repuesto.setCosto(costoUnitario);
        if (repuesto.getProveedor() == null) {
            repuesto.setProveedor(proveedor);
        }
        return c;
    }
}
