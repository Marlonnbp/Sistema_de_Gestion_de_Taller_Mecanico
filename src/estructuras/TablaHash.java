package estructuras;

/**
 * Tabla hash propia (encadenamiento separado) con claves de texto.
 * Las claves no distinguen mayúsculas ni minúsculas.
 * Complejidad: insertar y buscar O(1) promedio; el redimensionado se amortiza.
 */
public class TablaHash<V> {

    private static final double FACTOR_CARGA = 0.75;

    private static final class Nodo<V> {
        final String clave;
        V valor;
        Nodo<V> siguiente;

        Nodo(String clave, V valor, Nodo<V> siguiente) {
            this.clave = clave;
            this.valor = valor;
            this.siguiente = siguiente;
        }
    }

    private Nodo<V>[] cubetas;
    private int tamanio;

    public TablaHash() {
        cubetas = crear(64);
    }

    @SuppressWarnings("unchecked")
    private static <V> Nodo<V>[] crear(int capacidad) {
        return (Nodo<V>[]) new Nodo[capacidad];
    }

    private static String normalizar(String clave) {
        return clave.trim().toLowerCase();
    }

    private static int indice(String clave, int capacidad) {
        int h = clave.hashCode();
        h ^= (h >>> 16);
        return (h & 0x7fffffff) % capacidad;
    }

    public V obtener(String clave) {
        if (clave == null) {
            return null;
        }
        String k = normalizar(clave);
        for (Nodo<V> n = cubetas[indice(k, cubetas.length)]; n != null; n = n.siguiente) {
            if (n.clave.equals(k)) {
                return n.valor;
            }
        }
        return null;
    }

    public boolean contiene(String clave) {
        return obtener(clave) != null;
    }

    public void poner(String clave, V valor) {
        String k = normalizar(clave);
        int i = indice(k, cubetas.length);
        for (Nodo<V> n = cubetas[i]; n != null; n = n.siguiente) {
            if (n.clave.equals(k)) {
                n.valor = valor;
                return;
            }
        }
        cubetas[i] = new Nodo<>(k, valor, cubetas[i]);
        tamanio++;
        if (tamanio > cubetas.length * FACTOR_CARGA) {
            redimensionar();
        }
    }

    private void redimensionar() {
        Nodo<V>[] nuevas = crear(cubetas.length * 2);
        for (Nodo<V> cabeza : cubetas) {
            for (Nodo<V> n = cabeza; n != null; ) {
                Nodo<V> sig = n.siguiente;
                int i = indice(n.clave, nuevas.length);
                n.siguiente = nuevas[i];
                nuevas[i] = n;
                n = sig;
            }
        }
        cubetas = nuevas;
    }

    public int tamanio() {
        return tamanio;
    }
}
