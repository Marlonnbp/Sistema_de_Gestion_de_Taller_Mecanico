package gestores;

import modelo.Cliente;
import modelo.TipoDocumento;
import util.ReglaNegocioException;
import util.Validador;

public class GestorClientes extends GestorEntidades<Cliente> {

    public GestorClientes() {
        super(Cliente[]::new);
    }

    public Cliente crear(TipoDocumento tipo, String documento, String nombres, String telefono, String correo,
            String direccion) {
        String doc = Validador.documento(tipo, documento);
        exigirClaveLibre(doc);
        Cliente c = new Cliente(tipo, doc, Validador.requerido(nombres, "Nombres / Razón social"),
                Validador.telefono(telefono), Validador.correo(correo), Validador.opcional(direccion));
        agregar(c);
        return c;
    }

    /** Modifica el mismo objeto para que vehículos y órdenes vean los datos nuevos. */
    public void actualizar(String documento, TipoDocumento tipo, String nombres, String telefono, String correo,
            String direccion) {
        Cliente c = obtener(documento);
        Validador.documento(tipo, c.getDocumento());
        String nombreValido = Validador.requerido(nombres, "Nombres / Razón social");
        String telefonoValido = Validador.telefono(telefono);
        String correoValido = Validador.correo(correo);
        c.setTipoDocumento(tipo);
        c.setNombres(nombreValido);
        c.setTelefono(telefonoValido);
        c.setCorreo(correoValido);
        c.setDireccion(Validador.opcional(direccion));
    }

    /** Búsqueda parcial por documento, nombre o teléfono. */
    public Cliente[] buscar(String criterio, boolean incluirInactivos) {
        return filtrar(c -> (incluirInactivos || c.isActivo())
                && (contiene(c.getDocumento(), criterio) || contiene(c.getNombres(), criterio)
                || contiene(c.getTelefono(), criterio)));
    }

    @Override
    public Cliente obtener(String documento) {
        Cliente c = leer(documento);
        if (c == null) {
            throw new ReglaNegocioException("No existe un cliente activo con el documento: " + documento);
        }
        return c;
    }
}
