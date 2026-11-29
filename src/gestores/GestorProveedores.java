package gestores;

import modelo.Proveedor;
import modelo.TipoDocumento;
import util.Validador;

public class GestorProveedores extends GestorEntidades<Proveedor> {

    public GestorProveedores() {
        super(Proveedor[]::new);
    }

    public Proveedor crear(String ruc, String razonSocial, String contacto, String telefono, String correo,
            String direccion) {
        String id = Validador.documento(TipoDocumento.RUC, ruc);
        exigirClaveLibre(id);
        Proveedor p = new Proveedor(id, Validador.requerido(razonSocial, "Razón social"),
                Validador.opcional(contacto), Validador.telefono(telefono), Validador.correo(correo),
                Validador.opcional(direccion));
        agregar(p);
        return p;
    }

    public void actualizar(String ruc, String razonSocial, String contacto, String telefono, String correo,
            String direccion) {
        Proveedor p = obtener(ruc);
        String razon = Validador.requerido(razonSocial, "Razón social");
        String telefonoValido = Validador.telefono(telefono);
        String correoValido = Validador.correo(correo);
        p.setRazonSocial(razon);
        p.setContacto(Validador.opcional(contacto));
        p.setTelefono(telefonoValido);
        p.setCorreo(correoValido);
        p.setDireccion(Validador.opcional(direccion));
    }

    public Proveedor[] buscar(String criterio, boolean incluirInactivos) {
        return filtrar(p -> (incluirInactivos || p.isActivo())
                && (contiene(p.getRuc(), criterio) || contiene(p.getRazonSocial(), criterio)
                || contiene(p.getContacto(), criterio)));
    }
}
