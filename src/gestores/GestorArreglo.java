package gestores;

import estructuras.Ordenador;
import estructuras.TablaHash;
import java.util.Arrays;
import java.util.Comparator;
import java.util.function.IntFunction;
import java.util.function.Predicate;
import modelo.Identificable;

/**
 * Clase intermedia base: administra un arreglo de objetos que crece cuando se llena.
 * Además mantiene un índice hash por clave, de modo que buscar por clave es O(1) promedio
 * (antes era una búsqueda lineal O(n)) y agregar n elementos pasa de O(n²) a O(n).
 * Las claves de los objetos no deben cambiar después de agregarlos.
 */
public abstract class GestorArreglo<T extends Identificable> {

    private final IntFunction<T[]> fabrica;
    private T[] datos;
    private int cantidad;
    private final TablaHash<T> indice = new TablaHash<>();
    /** Último número usado por prefijo de código (ORD, FAC...), para no recorrer todo el arreglo. */
    private final java.util.Map<String, Integer> ultimoCodigo = new java.util.HashMap<>();

    protected GestorArreglo(IntFunction<T[]> fabrica) {
        this.fabrica = fabrica;
        this.datos = fabrica.apply(50);
    }

    /** Agrega sin validar reglas de negocio; falla si la clave ya existe. */
    public void agregar(T objeto) {
        if (leerCualquiera(objeto.getClave()) != null) {
            throw new IllegalArgumentException("Clave duplicada: " + objeto.getClave());
        }
        if (cantidad == datos.length) {
            datos = Arrays.copyOf(datos, cantidad * 2);
        }
        datos[cantidad++] = objeto;
        indice.poner(objeto.getClave(), objeto);
        actualizarContadores(objeto.getClave());
    }

    /** Busca por clave, incluidos los registros dados de baja. O(1) promedio. */
    public T leerCualquiera(String clave) {
        return clave == null ? null : indice.obtener(clave);
    }

    public T[] listarTodos() {
        return Arrays.copyOf(datos, cantidad);
    }

    /** Copia de los datos ordenada con MergeSort propio (O(n log n), estable). */
    public T[] listarOrdenados(Comparator<? super T> orden) {
        return Ordenador.mergeSort(listarTodos(), orden);
    }

    public T[] filtrar(Predicate<T> condicion) {
        T[] resultado = fabrica.apply(cantidad);
        int n = 0;
        for (int i = 0; i < cantidad; i++) {
            if (condicion.test(datos[i])) {
                resultado[n++] = datos[i];
            }
        }
        return Arrays.copyOf(resultado, n);
    }

    /** Se detiene en el primer elemento que cumple (no construye arreglos intermedios). */
    public boolean existe(Predicate<T> condicion) {
        for (int i = 0; i < cantidad; i++) {
            if (condicion.test(datos[i])) {
                return true;
            }
        }
        return false;
    }

    public int getCantidad() {
        return cantidad;
    }

    /** Siguiente código correlativo, por ejemplo ORD-0003. O(1) después de la primera llamada. */
    protected String siguienteCodigo(String prefijo) {
        Integer mayor = ultimoCodigo.get(prefijo);
        if (mayor == null) {
            mayor = 0;
            for (int i = 0; i < cantidad; i++) {
                mayor = Math.max(mayor, numeroDe(datos[i].getClave(), prefijo));
            }
        }
        ultimoCodigo.put(prefijo, mayor + 1);
        return String.format("%s-%04d", prefijo, mayor + 1);
    }

    private void actualizarContadores(String clave) {
        for (java.util.Map.Entry<String, Integer> e : ultimoCodigo.entrySet()) {
            e.setValue(Math.max(e.getValue(), numeroDe(clave, e.getKey())));
        }
    }

    private static int numeroDe(String clave, String prefijo) {
        if (clave.startsWith(prefijo + "-") && clave.substring(prefijo.length() + 1).matches("[0-9]{1,9}")) {
            return Integer.parseInt(clave.substring(prefijo.length() + 1));
        }
        return 0;
    }

    protected static boolean contiene(String texto, String criterio) {
        return texto != null && texto.toLowerCase().contains(criterio.trim().toLowerCase());
    }
}
