package gestores;

import estructuras.ColaPrioridad;
import estructuras.Ordenador;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import modelo.EstadoOrden;
import modelo.Factura;
import modelo.ItemCotizacion;
import modelo.OrdenTrabajo;
import modelo.Repuesto;
import modelo.RolUsuario;
import modelo.Usuario;

/** Reportes del taller. Usan los ordenamientos y la cola de prioridad propios del paquete estructuras. */
public final class Estadisticas {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/uuuu");

    private Estadisticas() {
    }

    /** Órdenes en espera: primero las de entrega estimada más próxima; las sin fecha, al final. */
    public static OrdenTrabajo[] colaDeEspera(Taller t) {
        ColaPrioridad<OrdenTrabajo> cola = new ColaPrioridad<>(Comparator
                .comparing((OrdenTrabajo o) -> fechaEntrega(o))
                .thenComparing(OrdenTrabajo::getFechaIngreso));
        for (OrdenTrabajo o : t.getOrdenes().filtrar(x -> x.getEstado() == EstadoOrden.EN_ESPERA)) {
            cola.insertar(o);
        }
        OrdenTrabajo[] resultado = new OrdenTrabajo[cola.tamanio()];
        for (int i = 0; i < resultado.length; i++) {
            resultado[i] = cola.extraer();
        }
        return resultado;
    }

    private static LocalDate fechaEntrega(OrdenTrabajo o) {
        try {
            return LocalDate.parse(o.getFechaEntregaEstimada(), FECHA);
        } catch (DateTimeParseException ex) {
            return LocalDate.MAX;
        }
    }

    public static String reporteColaEspera(Taller t) {
        StringBuilder sb = new StringBuilder("ÓRDENES EN ESPERA (por prioridad de entrega)\n\n");
        OrdenTrabajo[] cola = colaDeEspera(t);
        for (int i = 0; i < cola.length; i++) {
            OrdenTrabajo o = cola[i];
            sb.append(String.format("%2d. %-9s %-9s entrega: %-10s %s%n", i + 1, o.getCodigo(),
                    o.getVehiculo().getPlaca(),
                    o.getFechaEntregaEstimada().isEmpty() ? "sin fecha" : o.getFechaEntregaEstimada(),
                    o.getMotivoIngreso()));
        }
        return cola.length == 0 ? sb.append("No hay órdenes en espera.\n").toString() : sb.toString();
    }

    public static String reporteIngresosPorMes(Taller t) {
        Factura[] facturas = t.getFacturas().listarOrdenados(Comparator.comparing(Factura::getFechaEmision));
        SimpleDateFormat mes = new SimpleDateFormat("yyyy-MM");
        StringBuilder sb = new StringBuilder("INGRESOS POR MES\n\n");
        String actual = null;
        double suma = 0, total = 0;
        int cantidad = 0;
        for (Factura f : facturas) {
            String m = mes.format(f.getFechaEmision());
            if (actual != null && !actual.equals(m)) {
                sb.append(String.format("%s   %3d facturas   S/ %10.2f%n", actual, cantidad, suma));
                suma = 0;
                cantidad = 0;
            }
            actual = m;
            suma += f.getTotal();
            total += f.getTotal();
            cantidad++;
        }
        if (actual != null) {
            sb.append(String.format("%s   %3d facturas   S/ %10.2f%n", actual, cantidad, suma));
        }
        return sb.append(String.format("%nTOTAL: S/ %.2f en %d facturas%n", total, facturas.length)).toString();
    }

    /** Cuenta unidades por repuesto (tabla hash) y ordena el ranking con QuickSort propio. */
    public static String reporteRepuestosMasUsados(Taller t) {
        Map<String, Integer> usados = new HashMap<>();
        Map<String, String> nombres = new HashMap<>();
        for (OrdenTrabajo o : t.getOrdenes().listarTodos()) {
            if (o.getEstado() == EstadoOrden.ANULADA) {
                continue;
            }
            for (int i = 0; i < o.getCantidadItems(); i++) {
                ItemCotizacion it = o.getItem(i);
                if (it.getReferencia() instanceof Repuesto) {
                    usados.merge(it.getReferencia().getCodigo(), it.getCantidad(), Integer::sum);
                    nombres.put(it.getReferencia().getCodigo(), it.getDescripcion());
                }
            }
        }
        @SuppressWarnings("unchecked")
        Map.Entry<String, Integer>[] ranking = usados.entrySet().toArray(new Map.Entry[0]);
        Ordenador.quickSort(ranking, (a, b) -> Integer.compare(b.getValue(), a.getValue()));
        StringBuilder sb = new StringBuilder("REPUESTOS MÁS USADOS\n\n");
        for (int i = 0; i < ranking.length; i++) {
            sb.append(String.format("%2d. %-10s %-35.35s %5d u.%n", i + 1, ranking[i].getKey(),
                    nombres.get(ranking[i].getKey()), ranking[i].getValue()));
        }
        return ranking.length == 0 ? sb.append("Aún no se usaron repuestos.\n").toString() : sb.toString();
    }

    public static String reporteStockBajo(Taller t) {
        Repuesto[] bajos = t.getCatalogo().listarRepuestos();
        int n = 0;
        for (Repuesto r : bajos) {
            if (r.tieneStockBajo()) {
                bajos[n++] = r;
            }
        }
        bajos = java.util.Arrays.copyOf(bajos, n);
        Ordenador.mergeSort(bajos, Comparator.comparingInt(r -> r.getStock() - r.getStockMinimo()));
        StringBuilder sb = new StringBuilder("REPUESTOS CON STOCK BAJO (más críticos primero)\n\n");
        for (Repuesto r : bajos) {
            sb.append(String.format("%-10s %-35.35s stock %4d / mínimo %4d  prov: %s%n", r.getCodigo(), r.getNombre(),
                    r.getStock(), r.getStockMinimo(), r.getProveedor() == null ? "-" : r.getProveedor()));
        }
        return bajos.length == 0 ? sb.append("Todo el stock está sobre el mínimo.\n").toString() : sb.toString();
    }

    public static String reporteCargaMecanicos(Taller t) {
        Usuario[] mecanicos = t.getUsuarios().filtrar(u -> u.isActivo() && u.getRol() == RolUsuario.MECANICO);
        Map<Usuario, int[]> carga = new HashMap<>();
        for (Usuario u : mecanicos) {
            carga.put(u, new int[2]);
        }
        for (OrdenTrabajo o : t.getOrdenes().listarTodos()) {
            int[] c = o.getMecanico() == null ? null : carga.get(o.getMecanico());
            if (c != null) {
                c[o.estaActiva() ? 0 : 1]++;
            }
        }
        Ordenador.mergeSort(mecanicos, Comparator.comparingInt((Usuario u) -> carga.get(u)[0]).reversed());
        StringBuilder sb = new StringBuilder("CARGA DE TRABAJO POR MECÁNICO\n\n");
        for (Usuario u : mecanicos) {
            sb.append(String.format("%-30.30s activas: %3d   cerradas: %3d%n", u.getNombreCompleto(),
                    carga.get(u)[0], carga.get(u)[1]));
        }
        return mecanicos.length == 0 ? sb.append("No hay mecánicos activos.\n").toString() : sb.toString();
    }
}
