package gestores;

import estructuras.Ordenador;
import java.text.SimpleDateFormat;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import modelo.Cliente;
import modelo.Compra;
import modelo.Factura;
import modelo.OrdenTrabajo;
import modelo.Proveedor;
import modelo.Repuesto;
import modelo.Vehiculo;

/** Historiales por cliente y proveedor, comparador de precios y resumen del tablero de inicio. */
public final class Historiales {

    private static final SimpleDateFormat FECHA = new SimpleDateFormat("dd/MM/yyyy");

    private Historiales() {
    }

    public static String cliente(Taller t, Cliente c) {
        StringBuilder sb = new StringBuilder();
        sb.append("CLIENTE: ").append(c.getNombres()).append("\n");
        sb.append(c.getTipoDocumento()).append(" ").append(c.getDocumento()).append(" | Tel: ").append(c.getTelefono())
                .append(" | ").append(c.getCorreo()).append("\n");
        sb.append("Cliente desde: ").append(FECHA.format(c.getFechaRegistro())).append("\n\n");

        sb.append("VEHÍCULOS\n");
        Vehiculo[] vehiculos = t.getVehiculos().filtrar(v -> v.getPropietario() == c);
        for (Vehiculo v : vehiculos) {
            sb.append(String.format("  %s | %,d km %s%n", v.getDescripcion(), v.getKilometraje(),
                    v.isActivo() ? "" : "(inactivo)"));
        }
        if (vehiculos.length == 0) {
            sb.append("  (ninguno)\n");
        }

        OrdenTrabajo[] ordenes = t.getOrdenes().listarOrdenados(
                Comparator.comparing(OrdenTrabajo::getFechaIngreso).reversed());
        sb.append("\nÓRDENES (más recientes primero)\n");
        int cantidad = 0;
        double facturado = 0;
        for (OrdenTrabajo o : ordenes) {
            if (o.getCliente() != c) {
                continue;
            }
            cantidad++;
            Factura f = t.getFacturas().buscarPorOrden(o);
            if (f != null) {
                facturado += f.getTotal();
            }
            sb.append(String.format("  %s  %s  %-18s %-9s S/ %9.2f  %s%n", o.getCodigo(), FECHA.format(o.getFechaIngreso()),
                    o.getEstado(), o.getVehiculo().getPlaca(), o.calcularTotal(), o.getMotivoIngreso()));
        }
        if (cantidad == 0) {
            sb.append("  (sin órdenes)\n");
        }
        sb.append(String.format("%nTotal de órdenes: %d | Total facturado: S/ %.2f%n", cantidad, facturado));
        return sb.toString();
    }

    public static String proveedor(Taller t, Proveedor p) {
        StringBuilder sb = new StringBuilder();
        sb.append("PROVEEDOR: ").append(p.getRazonSocial()).append(" (RUC ").append(p.getRuc()).append(")\n");
        sb.append("Contacto: ").append(p.getContacto()).append(" | Tel: ").append(p.getTelefono()).append("\n\n");
        sb.append("REPUESTOS QUE ABASTECE\n");
        Repuesto[] abastece = t.getCatalogo().listarRepuestos();
        int n = 0;
        for (Repuesto r : abastece) {
            if (r.getProveedor() == p) {
                sb.append(String.format("  %-10s %-32.32s stock %4d%n", r.getCodigo(), r.getNombre(), r.getStock()));
                n++;
            }
        }
        if (n == 0) {
            sb.append("  (ninguno)\n");
        }
        sb.append("\nCOMPRAS (más recientes primero)\n");
        Compra[] compras = t.getCompras().listarOrdenados(Comparator.comparing(Compra::getFecha).reversed());
        int cantidad = 0;
        double gastado = 0;
        for (Compra c : compras) {
            if (c.getProveedor() != p) {
                continue;
            }
            cantidad++;
            gastado += c.getCantidad() * c.getCostoUnitario();
            sb.append(String.format("  %s  %s  %-10s %4d u. x S/ %8.2f%n", c.getNumero(), FECHA.format(c.getFecha()),
                    c.getRepuesto().getCodigo(), c.getCantidad(), c.getCostoUnitario()));
        }
        if (cantidad == 0) {
            sb.append("  (sin compras)\n");
        }
        sb.append(String.format("%nTotal de compras: %d | Total gastado: S/ %.2f%n", cantidad, gastado));
        return sb.toString();
    }

    /**
     * Para cada repuesto comprado a más de un proveedor muestra el costo unitario más reciente
     * de cada uno y marca el más barato.
     */
    public static String compararProveedores(Taller t) {
        Compra[] compras = t.getCompras().listarOrdenados(Comparator.comparing(Compra::getFecha));
        // repuesto -> (proveedor -> último costo); como están en orden de fecha, la última compra pisa a las anteriores
        Map<String, Map<Proveedor, Double>> porRepuesto = new HashMap<>();
        Map<String, Repuesto> repuestos = new HashMap<>();
        for (Compra c : compras) {
            porRepuesto.computeIfAbsent(c.getRepuesto().getCodigo(), k -> new HashMap<>())
                    .put(c.getProveedor(), c.getCostoUnitario());
            repuestos.put(c.getRepuesto().getCodigo(), c.getRepuesto());
        }
        String[] codigos = porRepuesto.keySet().toArray(new String[0]);
        Ordenador.quickSort(codigos, String::compareToIgnoreCase);
        StringBuilder sb = new StringBuilder("COMPARADOR DE PRECIOS DE COMPRA POR PROVEEDOR\n");
        boolean alguno = false;
        for (String codigo : codigos) {
            Map<Proveedor, Double> precios = porRepuesto.get(codigo);
            if (precios.size() < 2) {
                continue;
            }
            alguno = true;
            Proveedor mejor = null;
            for (Map.Entry<Proveedor, Double> e : precios.entrySet()) {
                if (mejor == null || e.getValue() < precios.get(mejor)) {
                    mejor = e.getKey();
                }
            }
            sb.append("\n").append(codigo).append(" - ").append(repuestos.get(codigo).getNombre()).append("\n");
            for (Map.Entry<Proveedor, Double> e : precios.entrySet()) {
                sb.append(String.format("   %-30.30s S/ %9.2f %s%n", e.getKey().getRazonSocial(), e.getValue(),
                        e.getKey() == mejor ? "  <- más barato" : ""));
            }
        }
        return alguno ? sb.toString()
                : sb.append("\nAún no hay repuestos comprados a más de un proveedor.\n").toString();
    }

    /** Datos de la pantalla de inicio. */
    public static String resumenInicio(Taller t) {
        int enEspera = 0, enProceso = 0, listas = 0;
        for (OrdenTrabajo o : t.getOrdenes().listarTodos()) {
            switch (o.getEstado()) {
                case EN_ESPERA -> enEspera++;
                case EN_DIAGNOSTICO, COTIZADA, APROBADA -> enProceso++;
                case LISTA_PARA_ENTREGA -> listas++;
                default -> { }
            }
        }
        java.time.YearMonth mesActual = java.time.YearMonth.now();
        double ingresosMes = 0;
        int facturasMes = 0;
        for (Factura f : t.getFacturas().listarTodos()) {
            java.time.YearMonth m = java.time.YearMonth.from(f.getFechaEmision().toInstant()
                    .atZone(java.time.ZoneId.systemDefault()));
            if (m.equals(mesActual)) {
                ingresosMes += f.getTotal();
                facturasMes++;
            }
        }
        int stockBajo = 0;
        for (Repuesto r : t.getCatalogo().listarRepuestos()) {
            if (r.tieneStockBajo()) {
                stockBajo++;
            }
        }
        return String.format("""
                RESUMEN DEL TALLER

                Órdenes en espera:            %d
                Órdenes en proceso:           %d
                Listas para entrega:          %d

                Ingresos del mes:             S/ %.2f  (%d facturas)
                Repuestos con stock bajo:     %d

                Clientes activos:             %d
                Vehículos activos:            %d
                Ítems en catálogo:            %d
                """, enEspera, enProceso, listas, ingresosMes, facturasMes, stockBajo,
                t.getClientes().listarActivos().length, t.getVehiculos().listarActivos().length,
                t.getCatalogo().listarActivos().length);
    }
}
