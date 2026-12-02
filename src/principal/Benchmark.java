package principal;

import estructuras.Ordenador;
import gestores.GestorArreglo;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Random;
import modelo.Identificable;

/**
 * Comparativa de rendimiento para el informe del curso (complejidad algorítmica).
 * Ejecutar: java -cp out/terminal principal.Benchmark [n]
 */
public class Benchmark {

    record Dato(String clave) implements Identificable {
        @Override
        public String getClave() { return clave; }
    }

    static class GestorDatos extends GestorArreglo<Dato> {
        GestorDatos() { super(Dato[]::new); }
    }

    public static void main(String[] args) {
        int n = args.length > 0 ? Integer.parseInt(args[0]) : 20_000;
        Random azar = new Random(42);
        Dato[] datos = new Dato[n];
        for (int i = 0; i < n; i++) {
            datos[i] = new Dato("K" + azar.nextInt(Integer.MAX_VALUE) + "-" + i);
        }
        String[] consultas = new String[n];
        for (int i = 0; i < n; i++) {
            consultas[i] = datos[azar.nextInt(n)].clave();
        }
        System.out.println("n = " + n + " registros, " + n + " búsquedas\n");
        System.out.printf("%-48s %10s%n", "Operación", "ms");

        // Búsqueda lineal (como era GestorArreglo antes)
        long t = System.nanoTime();
        int hallados = 0;
        for (String q : consultas) {
            for (Dato d : datos) {
                if (d.clave().equalsIgnoreCase(q)) { hallados++; break; }
            }
        }
        mostrar("Búsqueda lineal  O(n) por consulta", t, hallados, n);

        // Índice hash propio
        GestorDatos gestor = new GestorDatos();
        t = System.nanoTime();
        for (Dato d : datos) gestor.agregar(d);
        mostrar("Insertar n elementos con índice hash  O(n)", t, gestor.getCantidad(), n);
        t = System.nanoTime();
        hallados = 0;
        for (String q : consultas) if (gestor.leerCualquiera(q) != null) hallados++;
        mostrar("Búsqueda con tabla hash  O(1) promedio", t, hallados, n);

        // Búsqueda binaria sobre arreglo ordenado
        Comparator<Dato> porClave = Comparator.comparing(Dato::clave);
        Dato[] ordenado = Ordenador.mergeSort(datos.clone(), porClave);
        t = System.nanoTime();
        hallados = 0;
        for (String q : consultas) if (Ordenador.busquedaBinaria(ordenado, new Dato(q), porClave) >= 0) hallados++;
        mostrar("Búsqueda binaria  O(log n)", t, hallados, n);

        System.out.println();
        t = System.nanoTime();
        Dato[] copia = insercion(datos.clone(), porClave);
        mostrar("Ordenar: inserción  O(n²)", t, copia.length, n);
        t = System.nanoTime();
        copia = Ordenador.mergeSort(datos.clone(), porClave);
        mostrar("Ordenar: MergeSort propio  O(n log n)", t, copia.length, n);
        t = System.nanoTime();
        copia = Ordenador.quickSort(datos.clone(), porClave);
        mostrar("Ordenar: QuickSort propio  O(n log n)", t, copia.length, n);
        t = System.nanoTime();
        copia = datos.clone();
        Arrays.sort(copia, porClave);
        mostrar("Ordenar: Arrays.sort (referencia)", t, copia.length, n);
    }

    private static <T> T[] insercion(T[] a, Comparator<T> orden) {
        for (int i = 1; i < a.length; i++) {
            T x = a[i];
            int j = i - 1;
            while (j >= 0 && orden.compare(a[j], x) > 0) {
                a[j + 1] = a[j];
                j--;
            }
            a[j + 1] = x;
        }
        return a;
    }

    private static void mostrar(String nombre, long inicio, int resultado, int esperado) {
        double ms = (System.nanoTime() - inicio) / 1_000_000.0;
        System.out.printf("%-48s %10.2f%s%n", nombre, ms, resultado == esperado ? "" : "   <-- resultado inesperado: " + resultado);
    }
}
