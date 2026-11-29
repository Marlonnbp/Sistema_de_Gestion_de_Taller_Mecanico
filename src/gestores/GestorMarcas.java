package gestores;

import modelo.Marca;
import util.ReglaNegocioException;
import util.Validador;

public class GestorMarcas extends GestorEntidades<Marca> {

    public GestorMarcas() {
        super(Marca[]::new);
    }

    public Marca crear(String nombre) {
        Marca m = new Marca(siguienteCodigo("MAR"), validarNombre(nombre, null));
        agregar(m);
        return m;
    }

    public void actualizar(String codigo, String nombre) {
        Marca m = obtener(codigo);
        m.setNombre(validarNombre(nombre, m));
    }

    private String validarNombre(String nombre, Marca propia) {
        String valor = Validador.requerido(nombre, "Nombre de la marca");
        if (existe(m -> m != propia && m.getNombre().equalsIgnoreCase(valor))) {
            throw new ReglaNegocioException("Ya existe la marca " + valor + " (activa o inactiva).");
        }
        return valor;
    }

    public Marca[] buscar(String criterio, boolean incluirInactivos) {
        return filtrar(m -> (incluirInactivos || m.isActivo()) && contiene(m.getNombre(), criterio));
    }
}
