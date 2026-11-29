package gestores;

import java.util.function.IntFunction;
import modelo.Entidad;
import util.ReglaNegocioException;

/** Gestor de registros con baja lógica y reactivación. */
public abstract class GestorEntidades<T extends Entidad> extends GestorArreglo<T> {

    protected GestorEntidades(IntFunction<T[]> fabrica) {
        super(fabrica);
    }

    /** Devuelve el registro solo si está activo. */
    public T leer(String clave) {
        T objeto = leerCualquiera(clave);
        return objeto != null && objeto.isActivo() ? objeto : null;
    }

    public T[] listarActivos() {
        return filtrar(Entidad::isActivo);
    }

    /** Devuelve el registro activo o explica que no existe. */
    public T obtener(String clave) {
        T objeto = leer(clave);
        if (objeto == null) {
            throw new ReglaNegocioException("No existe un registro activo con la clave: " + clave);
        }
        return objeto;
    }

    protected void exigirClaveLibre(String clave) {
        T existente = leerCualquiera(clave);
        if (existente != null) {
            throw new ReglaNegocioException(existente.isActivo()
                    ? "Ya existe un registro con la clave " + clave + "."
                    : "La clave " + clave + " pertenece a un registro dado de baja. "
                    + "Marque 'Ver inactivos', selecciónelo y pulse 'Reactivar'.");
        }
    }
}
