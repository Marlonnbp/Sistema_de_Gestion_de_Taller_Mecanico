package pruebas;

import estructuras.ColaPrioridad;
import estructuras.Ordenador;
import estructuras.TablaHash;
import gestores.GestorArreglo;
import gestores.Taller;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Random;
import modelo.Identificable;
import persistencia.GestorArchivos;
import persistencia.GestorBD;

/**
 * Pruebas automáticas sin dependencias externas.
 * Ejecutar: java -cp "out/terminal;lib/*" pruebas.Pruebas   (en Linux/macOS usar ':' en lugar de ';')
 */
public class Pruebas {

    private static int fallos;
    private static int total;

    record Dato(String clave) implements Identificable {
        @Override
        public String getClave() { return clave; }
    }

    static class GestorDatos extends GestorArreglo<Dato> {
        GestorDatos() { super(Dato[]::new); }
        String siguiente() { return siguienteCodigo("ORD"); }
    }

    public static void main(String[] args) throws Exception {
        probarOrdenamiento();
        probarBusquedaBinaria();
        probarColaPrioridad();
        probarTablaHash();
        probarGestorArreglo();
        probarBaseDeDatos();
        System.out.println("\n" + (total - fallos) + "/" + total + " pruebas correctas");
        System.exit(fallos == 0 ? 0 : 1);
    }

    static void verificar(boolean condicion, String nombre) {
        total++;
        if (!condicion) {
            fallos++;
        }
        System.out.println((condicion ? "OK     " : "FALLÓ  ") + nombre);
    }

    static void probarOrdenamiento() {
        Random r = new Random(1);
        boolean merge = true, quick = true;
        for (int vez = 0; vez < 200; vez++) {
            Integer[] a = new Integer[r.nextInt(300)];
            for (int i = 0; i < a.length; i++) a[i] = r.nextInt(50); // con repetidos
            Integer[] esperado = a.clone();
            Arrays.sort(esperado);
            merge &= Arrays.equals(Ordenador.mergeSort(a.clone(), Comparator.naturalOrder()), esperado);
            quick &= Arrays.equals(Ordenador.quickSort(a.clone(), Comparator.naturalOrder()), esperado);
        }
        verificar(merge, "MergeSort coincide con Arrays.sort (200 casos aleatorios)");
        verificar(quick, "QuickSort coincide con Arrays.sort (200 casos aleatorios)");
        Integer[] ya = {1, 2, 3, 4, 5};
        verificar(Arrays.equals(Ordenador.quickSort(ya.clone(), Comparator.naturalOrder()), ya), "QuickSort con arreglo ya ordenado");
        // Estabilidad de MergeSort: orden por longitud respetando el orden original
        String[] s = {"bb", "a", "cc", "d", "ee"};
        verificar(Arrays.equals(Ordenador.mergeSort(s, Comparator.comparingInt(String::length)),
                new String[]{"a", "d", "bb", "cc", "ee"}), "MergeSort es estable");
    }

    static void probarBusquedaBinaria() {
        Integer[] a = {1, 3, 5, 7, 9, 11};
        verificar(Ordenador.busquedaBinaria(a, 7, Comparator.naturalOrder()) == 3, "Búsqueda binaria encuentra");
        verificar(Ordenador.busquedaBinaria(a, 4, Comparator.naturalOrder()) == -1, "Búsqueda binaria no encuentra");
        verificar(Ordenador.busquedaBinaria(new Integer[0], 4, Comparator.naturalOrder()) == -1, "Búsqueda binaria en vacío");
    }

    static void probarColaPrioridad() {
        ColaPrioridad<Integer> c = new ColaPrioridad<>(Comparator.naturalOrder());
        int[] datos = {5, 3, 8, 1, 9, 2, 7, 3};
        for (int d : datos) c.insertar(d);
        StringBuilder sb = new StringBuilder();
        while (!c.estaVacia()) sb.append(c.extraer()).append(' ');
        verificar(sb.toString().equals("1 2 3 3 5 7 8 9 "), "Cola de prioridad extrae en orden: " + sb.toString().trim());
    }

    static void probarTablaHash() {
        TablaHash<Integer> t = new TablaHash<>();
        for (int i = 0; i < 5000; i++) t.poner("clave" + i, i);
        boolean ok = t.tamanio() == 5000;
        for (int i = 0; i < 5000; i++) ok &= t.obtener("CLAVE" + i) != null && t.obtener(" clave" + i + " ") == i;
        verificar(ok, "TablaHash guarda y recupera 5000 claves (sin distinguir mayúsculas)");
        verificar(t.obtener("noexiste") == null && t.obtener(null) == null, "TablaHash devuelve null si no existe");
        t.poner("clave1", 99);
        verificar(t.obtener("clave1") == 99 && t.tamanio() == 5000, "TablaHash reemplaza valor existente");
    }

    static void probarGestorArreglo() {
        GestorDatos g = new GestorDatos();
        g.agregar(new Dato("ORD-0005"));
        verificar(g.siguiente().equals("ORD-0006"), "siguienteCodigo calcula el máximo existente");
        verificar(g.siguiente().equals("ORD-0007"), "siguienteCodigo es correlativo");
        g.agregar(new Dato("ORD-0020"));
        verificar(g.siguiente().equals("ORD-0021"), "siguienteCodigo se actualiza al agregar un código mayor");
        boolean duplicado = false;
        try {
            g.agregar(new Dato("ord-0005"));
        } catch (IllegalArgumentException ex) {
            duplicado = true;
        }
        verificar(duplicado, "agregar rechaza claves duplicadas (sin distinguir mayúsculas)");
        verificar(g.leerCualquiera("ORD-0020") != null && g.existe(d -> d.clave().endsWith("20")), "leerCualquiera y existe");
    }

    /** Copia los datos .txt a una carpeta temporal, los pasa a SQLite y comprueba que se recuperan iguales. */
    static void probarBaseDeDatos() throws IOException {
        Path origen = Path.of("datos");
        Path temporal = Files.createTempDirectory("taller_prueba");
        if (Files.isDirectory(origen)) {
            try (var archivos = Files.list(origen)) {
                for (Path p : (Iterable<Path>) archivos.filter(Files::isRegularFile)::iterator) {
                    Files.copy(p, temporal.resolve(p.getFileName()));
                }
            }
        }
        Taller a = new Taller();
        new GestorArchivos(temporal).cargar(a);
        a.getCatalogo().registrarRepuesto("TST-A", "Repuesto A", "10", "0", "1", null, null);
        a.getCatalogo().registrarRepuesto("TST-B", "Repuesto B", "12", "0", "1", null, null);
        a.getCatalogo().registrarRepuesto("TST-C", "Repuesto C", "15", "7", "1", null, null);
        a.getCatalogo().vincularAlternativo("TST-A", "TST-B");
        a.getCatalogo().vincularAlternativo("TST-B", "TST-C");
        a.getAuditoria().registrar("admin", "Prueba", "acción; con \"símbolos\"");
        probarAlternativos(a);
        try (GestorBD bd = new GestorBD(temporal.resolve("prueba.db"))) {
            bd.guardar(a);
        }
        Taller b = new Taller();
        try (GestorBD bd = new GestorBD(temporal.resolve("prueba.db"))) {
            bd.cargar(b);
            bd.guardar(b); // un segundo guardado no debe fallar ni duplicar
        }
        verificar(a.getUsuarios().getCantidad() == b.getUsuarios().getCantidad(), "BD: usuarios (" + b.getUsuarios().getCantidad() + ")");
        verificar(a.getClientes().getCantidad() == b.getClientes().getCantidad(), "BD: clientes (" + b.getClientes().getCantidad() + ")");
        verificar(a.getVehiculos().getCantidad() == b.getVehiculos().getCantidad(), "BD: vehículos (" + b.getVehiculos().getCantidad() + ")");
        verificar(a.getCatalogo().getCantidad() == b.getCatalogo().getCantidad(), "BD: catálogo (" + b.getCatalogo().getCantidad() + ")");
        verificar(a.getOrdenes().getCantidad() == b.getOrdenes().getCantidad(), "BD: órdenes (" + b.getOrdenes().getCantidad() + ")");
        verificar(a.getFacturas().getCantidad() == b.getFacturas().getCantidad(), "BD: facturas (" + b.getFacturas().getCantidad() + ")");
        double ta = 0, tb = 0;
        for (var f : a.getFacturas().listarTodos()) ta += f.getTotal();
        for (var f : b.getFacturas().listarTodos()) tb += f.getTotal();
        verificar(Math.abs(ta - tb) < 0.001, "BD: suma de facturas igual (" + tb + ")");
        boolean items = true;
        for (var o : a.getOrdenes().listarTodos()) {
            var o2 = b.getOrdenes().leerCualquiera(o.getCodigo());
            items &= o2 != null && o2.getCantidadItems() == o.getCantidadItems() && o2.getEstado() == o.getEstado()
                    && Math.abs(o2.calcularTotal() - o.calcularTotal()) < 0.001;
        }
        verificar(items, "BD: cada orden conserva estado, ítems y total");
        verificar(b.getAuditoria().getCantidad() == a.getAuditoria().getCantidad(), "BD: auditoría conservada");
        verificar(((modelo.Repuesto) b.getCatalogo().leerCualquiera("TST-A")).tieneAlternativo(
                (modelo.Repuesto) b.getCatalogo().leerCualquiera("TST-B")), "BD: alternativos conservados");
        verificar(b.getCatalogo().paresAlternativos().length == 2, "BD: 2 pares de alternativos (sin duplicar)");

        // Mismo recorrido con los archivos .txt
        new GestorArchivos(temporal).guardar(a);
        Taller c = new Taller();
        new GestorArchivos(temporal).cargar(c);
        verificar(c.getAuditoria().getCantidad() == a.getAuditoria().getCantidad()
                && c.getAuditoria().listarTodos()[a.getAuditoria().getCantidad() - 1].getDetalle()
                        .equals("acción; con \"símbolos\""), "TXT: auditoría conservada con caracteres especiales");
        verificar(c.getCatalogo().paresAlternativos().length == 2, "TXT: alternativos conservados");

        // Exportación CSV
        Path csv = temporal.resolve("prueba.csv");
        util.Exportador.csv(csv, new String[]{"a", "b"}, new Object[][]{{"x;y", "=1+1"}, {"plano", null}});
        String texto = Files.readString(csv);
        verificar(texto.contains("\"x;y\"") && texto.contains("'=1+1"), "CSV: escapa ';' y neutraliza fórmulas");

        // Reportes con datos reales (no deben fallar)
        boolean reportes = gestores.Historiales.resumenInicio(b).contains("RESUMEN")
                && gestores.Historiales.compararProveedores(b).contains("COMPARADOR")
                && gestores.Estadisticas.reporteColaEspera(b).contains("ESPERA")
                && gestores.Estadisticas.reporteIngresosPorMes(b).contains("TOTAL");
        for (var cli : b.getClientes().listarTodos()) {
            reportes &= gestores.Historiales.cliente(b, cli).contains(cli.getDocumento());
        }
        for (var prov : b.getProveedores().listarTodos()) {
            reportes &= gestores.Historiales.proveedor(b, prov).contains(prov.getRuc());
        }
        verificar(reportes, "Historiales y reportes se generan con los datos reales");
        verificar(b.getClientes().similares(" " + b.getClientes().listarTodos()[0].getNombres().toUpperCase() + " ",
                "otro-doc").length >= 1, "Detección de clientes con nombre similar");
    }

    static void probarAlternativos(Taller t) {
        modelo.Repuesto a = (modelo.Repuesto) t.getCatalogo().leerCualquiera("TST-A");
        modelo.Repuesto[] r = t.getCatalogo().buscarAlternativas(a, 1, null);
        verificar(r.length == 1 && r[0].getCodigo().equals("TST-C"),
                "BFS: de A (sin stock) llega a C pasando por B (sin stock)");
        verificar(t.getCatalogo().buscarAlternativas(a, 50, null).length == 0, "BFS: sin alternativas si nadie tiene stock");
        boolean rechazado = false;
        try {
            t.getCatalogo().vincularAlternativo("TST-A", "TST-A");
        } catch (util.ReglaNegocioException ex) {
            rechazado = true;
        }
        verificar(rechazado, "Un repuesto no es alternativo de sí mismo");
        verificar(t.getCatalogo().paresAlternativos().length == 2, "Pares de alternativos sin duplicar");
    }
}
