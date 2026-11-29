package gestores;

import modelo.Marca;
import modelo.Modelo;
import modelo.TipoVehiculo;
import util.ReglaNegocioException;
import util.Validador;

public class GestorModelos extends GestorEntidades<Modelo> {

    public GestorModelos() {
        super(Modelo[]::new);
    }

    public Modelo crear(Marca marca, String nombre, TipoVehiculo tipo) {
        String valor = validar(marca, nombre, tipo, null);
        Modelo m = new Modelo(siguienteCodigo("MOD"), marca, valor, tipo);
        agregar(m);
        return m;
    }

    public void actualizar(String codigo, Marca marca, String nombre, TipoVehiculo tipo) {
        Modelo m = obtener(codigo);
        String valor = validar(marca, nombre, tipo, m);
        m.setMarca(marca);
        m.setNombre(valor);
        m.setTipo(tipo);
    }

    private String validar(Marca marca, String nombre, TipoVehiculo tipo, Modelo propio) {
        if (marca == null || !marca.isActivo()) {
            throw new ReglaNegocioException("Seleccione una marca activa.");
        }
        if (tipo == null) {
            throw new ReglaNegocioException("Seleccione el tipo de vehículo.");
        }
        String valor = Validador.requerido(nombre, "Nombre del modelo");
        if (existe(m -> m != propio && m.getMarca() == marca && m.getNombre().equalsIgnoreCase(valor))) {
            throw new ReglaNegocioException("La marca " + marca + " ya tiene el modelo " + valor + ".");
        }
        return valor;
    }

    public Modelo[] listarPorMarca(Marca marca) {
        return filtrar(m -> m.isActivo() && m.getMarca() == marca);
    }

    public Modelo[] buscar(String criterio, boolean incluirInactivos) {
        return filtrar(m -> (incluirInactivos || m.isActivo()) && contiene(m.getNombreCompleto(), criterio));
    }
}
