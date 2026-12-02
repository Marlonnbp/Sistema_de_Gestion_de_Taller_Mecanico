package vista;

import gestores.GestorProveedores;
import javax.swing.*;
import modelo.Proveedor;

class PanelProveedores extends PanelCrud {

    private final JTextField txtRuc = new JTextField();
    private final JTextField txtRazon = new JTextField();
    private final JTextField txtContacto = new JTextField();
    private final JTextField txtTelefono = new JTextField();
    private final JTextField txtCorreo = new JTextField();
    private final JTextField txtDireccion = new JTextField();
    private final GestorProveedores gestor;

    PanelProveedores(ContextoApp contexto) {
        super(contexto, true);
        gestor = contexto.getTaller().getProveedores();
        agregarBoton(Interfaz.boton("Historial de compras", Interfaz.CELESTE, () -> {
            if (getClaveActual() == null) {
                Interfaz.informar(this, "Seleccione un proveedor.");
                return;
            }
            Interfaz.mostrarTexto(this, "Historial del proveedor", gestores.Historiales.proveedor(contexto.getTaller(),
                    gestor.leerCualquiera(getClaveActual())));
        }));
        agregarBoton(Interfaz.boton("Comparar precios entre proveedores", Interfaz.CELESTE, () ->
                Interfaz.mostrarTexto(this, "Comparador de precios", gestores.Historiales.compararProveedores(contexto.getTaller()))));
        construir(new String[]{"RUC:", "Razón social:", "Contacto:", "Teléfono:", "Correo:", "Dirección:"},
                new JComponent[]{txtRuc, txtRazon, txtContacto, txtTelefono, txtCorreo, txtDireccion},
                "RUC", "Razón social", "Contacto", "Teléfono", "Correo", "Dirección", "Estado");
    }

    @Override
    protected Object[][] filas(String criterio, boolean incluirInactivos) {
        Proveedor[] lista = gestor.buscar(criterio, incluirInactivos);
        Object[][] filas = new Object[lista.length][];
        for (int i = 0; i < lista.length; i++) {
            Proveedor p = lista[i];
            filas[i] = new Object[]{p.getRuc(), p.getRazonSocial(), p.getContacto(), p.getTelefono(), p.getCorreo(),
                p.getDireccion(), p.getEstadoTexto()};
        }
        return filas;
    }

    @Override
    protected void mostrar(String clave) {
        Proveedor p = gestor.leerCualquiera(clave);
        txtRuc.setText(p.getRuc());
        txtRuc.setEditable(false);
        txtRazon.setText(p.getRazonSocial());
        txtContacto.setText(p.getContacto());
        txtTelefono.setText(p.getTelefono());
        txtCorreo.setText(p.getCorreo());
        txtDireccion.setText(p.getDireccion());
    }

    @Override
    protected void limpiarCampos() {
        for (JTextField campo : new JTextField[]{txtRuc, txtRazon, txtContacto, txtTelefono, txtCorreo, txtDireccion}) {
            campo.setText("");
        }
        txtRuc.setEditable(true);
    }

    @Override
    protected void registrar() {
        gestor.crear(txtRuc.getText(), txtRazon.getText(), txtContacto.getText(), txtTelefono.getText(),
                txtCorreo.getText(), txtDireccion.getText());
        Interfaz.informar(this, "Proveedor registrado.");
    }

    @Override
    protected void actualizar(String clave) {
        gestor.actualizar(clave, txtRazon.getText(), txtContacto.getText(), txtTelefono.getText(),
                txtCorreo.getText(), txtDireccion.getText());
    }

    @Override
    protected void darBaja(String clave) {
        contexto.getTaller().darBajaProveedor(clave);
    }

    @Override
    protected void reactivar(String clave) {
        contexto.getTaller().reactivarProveedor(clave);
    }
}
