package estructuras;

import java.util.Comparator;

/** Algoritmos de ordenamiento y búsqueda propios (sin usar java.util.Arrays.sort). */
public final class Ordenador {

    private Ordenador() {
    }

    /** MergeSort estable, O(n log n). Devuelve el mismo arreglo, ya ordenado. */
    public static <T> T[] mergeSort(T[] datos, Comparator<? super T> orden) {
        if (datos.length < 2) {
            return datos;
        }
        T[] auxiliar = datos.clone();
        ordenar(datos, auxiliar, 0, datos.length - 1, orden);
        return datos;
    }

    private static <T> void ordenar(T[] a, T[] aux, int ini, int fin, Comparator<? super T> orden) {
        if (ini >= fin) {
            return;
        }
        int medio = (ini + fin) >>> 1;
        ordenar(a, aux, ini, medio, orden);
        ordenar(a, aux, medio + 1, fin, orden);
        if (orden.compare(a[medio], a[medio + 1]) <= 0) {
            return; // ya están en orden
        }
        int i = ini, j = medio + 1, k = ini;
        while (i <= medio && j <= fin) {
            aux[k++] = orden.compare(a[i], a[j]) <= 0 ? a[i++] : a[j++];
        }
        while (i <= medio) {
            aux[k++] = a[i++];
        }
        while (j <= fin) {
            aux[k++] = a[j++];
        }
        System.arraycopy(aux, ini, a, ini, fin - ini + 1);
    }

    /** QuickSort con pivote mediana de tres, O(n log n) promedio. No es estable. */
    public static <T> T[] quickSort(T[] datos, Comparator<? super T> orden) {
        quick(datos, 0, datos.length - 1, orden);
        return datos;
    }

    private static <T> void quick(T[] a, int ini, int fin, Comparator<? super T> orden) {
        while (ini < fin) {
            int medio = (ini + fin) >>> 1;
            if (orden.compare(a[medio], a[ini]) < 0) intercambiar(a, medio, ini);
            if (orden.compare(a[fin], a[ini]) < 0) intercambiar(a, fin, ini);
            if (orden.compare(a[fin], a[medio]) < 0) intercambiar(a, fin, medio);
            T pivote = a[medio];
            int i = ini, j = fin;
            while (i <= j) {
                while (orden.compare(a[i], pivote) < 0) i++;
                while (orden.compare(a[j], pivote) > 0) j--;
                if (i <= j) {
                    intercambiar(a, i++, j--);
                }
            }
            // recursión en la parte menor y bucle en la mayor: pila O(log n)
            if (j - ini < fin - i) {
                quick(a, ini, j, orden);
                ini = i;
            } else {
                quick(a, i, fin, orden);
                fin = j;
            }
        }
    }

    private static <T> void intercambiar(T[] a, int i, int j) {
        T t = a[i];
        a[i] = a[j];
        a[j] = t;
    }

    /**
     * Búsqueda binaria en un arreglo ordenado con el mismo comparador. O(log n).
     * Devuelve el índice o -1 si no existe.
     */
    public static <T> int busquedaBinaria(T[] ordenado, T buscado, Comparator<? super T> orden) {
        int bajo = 0, alto = ordenado.length - 1;
        while (bajo <= alto) {
            int medio = (bajo + alto) >>> 1;
            int c = orden.compare(ordenado[medio], buscado);
            if (c == 0) {
                return medio;
            }
            if (c < 0) {
                bajo = medio + 1;
            } else {
                alto = medio - 1;
            }
        }
        return -1;
    }
}
