package gestores;

import modelo.Cliente;
import modelo.OrdenTrabajo;
import modelo.Usuario;
import modelo.Vehiculo;

public class GestorOrdenes extends GestorArreglo<OrdenTrabajo> {

    public GestorOrdenes() {
        super(OrdenTrabajo[]::new);
    }

    /** Las validaciones de apertura están en Taller.abrirOrden. */
    OrdenTrabajo crear(Cliente c, Vehiculo v, String motivo) {
        OrdenTrabajo nueva = new OrdenTrabajo(siguienteCodigo("ORD"), motivo, c, v);
        agregar(nueva);
        return nueva;
    }

    public OrdenTrabajo[] buscar(String criterio) {
        return filtrar(o -> contiene(o.getCodigo(), criterio) || contiene(o.getCliente().getDocumento(), criterio)
                || contiene(o.getCliente().getNombres(), criterio) || contiene(o.getVehiculo().getPlaca(), criterio));
    }

    public boolean tieneOrdenesActivas(Cliente c) {
        return existe(o -> o.estaActiva() && (o.getCliente() == c || o.getVehiculo().getPropietario() == c));
    }

    public boolean tieneOrdenActiva(Vehiculo v) {
        return existe(o -> o.estaActiva() && o.getVehiculo() == v);
    }

    public boolean tieneOrdenesActivas(Usuario mecanico) {
        return existe(o -> o.estaActiva() && o.getMecanico() == mecanico);
    }

    public OrdenTrabajo[] historialDe(Vehiculo v) {
        return filtrar(o -> o.getVehiculo() == v);
    }
}
