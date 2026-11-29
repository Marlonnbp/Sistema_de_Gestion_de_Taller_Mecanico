package gestores;

import java.util.Arrays;
import java.util.function.IntFunction;
import java.util.function.Predicate;
import modelo.Identificable;

/** Clase intermedia base: administra un arreglo de objetos que crece cuando se llena. */
public abstract class GestorArreglo<T extends Identificable> {

    private final IntFunction<T[]> fabrica;
    private T[] datos;
    private int cantidad;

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
    }

    /** Busca por clave, incluidos los registros dados de baja. */
    public T leerCualquiera(String clave) {
        if (clave == null) {
            return null;
        }
        for (int i = 0; i < cantidad; i++) {
            if (datos[i].getClave().equalsIgnoreCase(clave.trim())) {
                return datos[i];
            }
        }
        return null;
    }

    public T[] listarTodos() {
        return Arrays.copyOf(datos, cantidad);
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

    public boolean existe(Predicate<T> condicion) {
        return filtrar(condicion).length > 0;
    }

    public int getCantidad() {
        return cantidad;
    }

    /** Siguiente código correlativo, por ejemplo ORD-0003. */
    protected String siguienteCodigo(String prefijo) {
        int mayor = 0;
        for (int i = 0; i < cantidad; i++) {
            String clave = datos[i].getClave();
            if (clave.startsWith(prefijo + "-") && clave.substring(prefijo.length() + 1).matches("[0-9]{1,9}")) {
                mayor = Math.max(mayor, Integer.parseInt(clave.substring(prefijo.length() + 1)));
            }
        }
        return String.format("%s-%04d", prefijo, mayor + 1);
    }

    protected static boolean contiene(String texto, String criterio) {
        return texto != null && texto.toLowerCase().contains(criterio.trim().toLowerCase());
    }
}
