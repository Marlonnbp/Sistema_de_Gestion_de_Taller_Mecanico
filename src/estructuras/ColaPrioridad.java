package estructuras;

import java.util.Comparator;
import java.util.NoSuchElementException;

/**
 * Cola de prioridad implementada como montículo binario (min-heap) sobre un arreglo.
 * Insertar y extraer son O(log n); ver el primero es O(1).
 */
public class ColaPrioridad<T> {

    private Object[] heap = new Object[16];
    private int tamanio;
    private final Comparator<? super T> orden;

    public ColaPrioridad(Comparator<? super T> orden) {
        this.orden = orden;
    }

    public void insertar(T elemento) {
        if (tamanio == heap.length) {
            heap = java.util.Arrays.copyOf(heap, tamanio * 2);
        }
        heap[tamanio] = elemento;
        subir(tamanio++);
    }

    @SuppressWarnings("unchecked")
    public T verPrimero() {
        if (tamanio == 0) {
            throw new NoSuchElementException("La cola está vacía.");
        }
        return (T) heap[0];
    }

    @SuppressWarnings("unchecked")
    public T extraer() {
        T primero = verPrimero();
        heap[0] = heap[--tamanio];
        heap[tamanio] = null;
        if (tamanio > 0) {
            bajar(0);
        }
        return primero;
    }

    public boolean estaVacia() {
        return tamanio == 0;
    }

    public int tamanio() {
        return tamanio;
    }

    @SuppressWarnings("unchecked")
    private int comparar(int i, int j) {
        return orden.compare((T) heap[i], (T) heap[j]);
    }

    private void subir(int i) {
        while (i > 0) {
            int padre = (i - 1) / 2;
            if (comparar(i, padre) >= 0) {
                break;
            }
            intercambiar(i, padre);
            i = padre;
        }
    }

    private void bajar(int i) {
        while (true) {
            int menor = i, izq = 2 * i + 1, der = izq + 1;
            if (izq < tamanio && comparar(izq, menor) < 0) menor = izq;
            if (der < tamanio && comparar(der, menor) < 0) menor = der;
            if (menor == i) {
                return;
            }
            intercambiar(i, menor);
            i = menor;
        }
    }

    private void intercambiar(int i, int j) {
        Object t = heap[i];
        heap[i] = heap[j];
        heap[j] = t;
    }
}
