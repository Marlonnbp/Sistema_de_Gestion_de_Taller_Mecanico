package vista;

import modelo.Factura;
import modelo.ItemCotizacion;
import modelo.OrdenTrabajo;

/** Textos imprimibles: ficha de orden y comprobante. */
final class Reportes {

    private static final String LINEA = "------------------------------------------------------------\n";

    private Reportes() {
    }

    static String orden(OrdenTrabajo o) {
        StringBuilder sb = new StringBuilder(LINEA);
        sb.append(o.getCodigo()).append("  [").append(o.getEstado()).append("]  ")
                .append(Interfaz.fecha(o.getFechaIngreso())).append('\n');
        sb.append("Cliente:      ").append(o.getCliente()).append(" | Tel: ").append(o.getCliente().getTelefono()).append('\n');
        sb.append("Vehículo:     ").append(o.getVehiculo().getDescripcion()).append('\n');
        sb.append("Mecánico:     ").append(o.getMecanico() == null ? "Sin asignar" : o.getMecanico().getNombreCompleto()).append('\n');
        sb.append("Km ingreso:   ").append(o.getKilometrajeIngreso()).append(" | Combustible: ").append(o.getNivelCombustible()).append('\n');
        sb.append("Entrega est.: ").append(o.getFechaEntregaEstimada().isEmpty() ? "-" : o.getFechaEntregaEstimada()).append('\n');
        sb.append("Motivo:       ").append(o.getMotivoIngreso()).append('\n');
        sb.append("Observac.:    ").append(o.getObservaciones().isEmpty() ? "-" : o.getObservaciones()).append('\n');
        sb.append("Diagnóstico:  ").append(o.getDiagnostico() == null ? "Pendiente" : o.getDiagnostico().consultar()).append('\n');
        detalle(sb, o);
        sb.append(String.format("%-46s S/ %9.2f%n", "SUBTOTAL", o.calcularSubtotal()));
        sb.append(String.format("%-46s S/ %9.2f%n", "IGV (18%)", o.calcularIGV()));
        sb.append(String.format("%-46s S/ %9.2f%n", "TOTAL", o.calcularTotal()));
        return sb.toString();
    }

    static String comprobante(Factura f) {
        OrdenTrabajo o = f.getOrden();
        StringBuilder sb = new StringBuilder(LINEA);
        sb.append("              TALLER MECÁNICO - COMPROBANTE\n").append(LINEA);
        sb.append("Factura N°:   ").append(f.getNumero()).append('\n');
        sb.append("Fecha:        ").append(Interfaz.fecha(f.getFechaEmision())).append('\n');
        sb.append("Cliente:      ").append(f.getNombreCliente()).append(" (Doc: ").append(f.getDocumentoCliente()).append(")\n");
        sb.append("Vehículo:     ").append(f.getDescripcionVehiculo()).append('\n');
        sb.append("Orden N°:     ").append(o.getCodigo()).append('\n');
        sb.append("Pago:         ").append(f.getMetodoPago()).append('\n');
        detalle(sb, o);
        sb.append(String.format("%-46s S/ %9.2f%n", "SUBTOTAL", f.getSubtotal()));
        sb.append(String.format("%-46s S/ %9.2f%n", "IGV (18%)", f.getIgv()));
        sb.append(String.format("%-46s S/ %9.2f%n", "TOTAL A PAGAR", f.getTotal()));
        sb.append(LINEA).append("               ¡Gracias por su preferencia!\n");
        return sb.toString();
    }

    private static void detalle(StringBuilder sb, OrdenTrabajo o) {
        sb.append(LINEA);
        for (int i = 0; i < o.getCantidadItems(); i++) {
            ItemCotizacion it = o.getItem(i);
            sb.append(String.format("%-40.40s x%-4d S/ %9.2f%n", it.getDescripcion(), it.getCantidad(), it.calcularSubtotal()));
        }
        sb.append(LINEA);
    }
}
