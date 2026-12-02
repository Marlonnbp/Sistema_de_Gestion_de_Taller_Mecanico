package vista;

import javax.swing.*;
import modelo.Cliente;
import modelo.TipoDocumento;
import modelo.Vehiculo;

class PanelClientes extends PanelCrud {

    private final JComboBox<TipoDocumento> cmbTipo = new JComboBox<>(TipoDocumento.values());
    private final JTextField txtDocumento = new JTextField();
    private final JTextField txtNombres = new JTextField();
    private final JTextField txtTelefono = new JTextField();
    private final JTextField txtCorreo = new JTextField();
    private final JTextField txtDireccion = new JTextField();

    PanelClientes(ContextoApp contexto) {
        super(contexto, true);
        agregarBoton(Interfaz.boton("Consultar vehículos", Interfaz.CELESTE, this::verVehiculos));
        agregarBoton(Interfaz.boton("Historial del cliente", Interfaz.CELESTE, this::verHistorial));
        construir(new String[]{"Tipo doc.:", "N° documento:", "Nombres / Razón:", "Teléfono:", "Correo:", "Dirección:"},
                new JComponent[]{cmbTipo, txtDocumento, txtNombres, txtTelefono, txtCorreo, txtDireccion},
                "Documento", "Tipo", "Nombres / Razón social", "Teléfono", "Correo", "Dirección", "Vehículos", "Estado");
    }

    @Override
    protected Object[][] filas(String criterio, boolean incluirInactivos) {
        Cliente[] lista = contexto.getTaller().getClientes().buscar(criterio, incluirInactivos);
        Object[][] filas = new Object[lista.length][];
        for (int i = 0; i < lista.length; i++) {
            Cliente c = lista[i];
            filas[i] = new Object[]{c.getDocumento(), c.getTipoDocumento(), c.getNombres(), c.getTelefono(),
                c.getCorreo(), c.getDireccion(),
                contexto.getTaller().getVehiculos().listarPorCliente(c).length, c.getEstadoTexto()};
        }
        return filas;
    }

    @Override
    protected void mostrar(String clave) {
        Cliente c = contexto.getTaller().getClientes().leerCualquiera(clave);
        cmbTipo.setSelectedItem(c.getTipoDocumento());
        txtDocumento.setText(c.getDocumento());
        txtDocumento.setEditable(false);
        txtNombres.setText(c.getNombres());
        txtTelefono.setText(c.getTelefono());
        txtCorreo.setText(c.getCorreo());
        txtDireccion.setText(c.getDireccion());
    }

    @Override
    protected void limpiarCampos() {
        for (JTextField campo : new JTextField[]{txtDocumento, txtNombres, txtTelefono, txtCorreo, txtDireccion}) {
            campo.setText("");
        }
        txtDocumento.setEditable(true);
        cmbTipo.setSelectedIndex(0);
    }

    @Override
    protected void registrar() {
        Cliente[] parecidos = contexto.getTaller().getClientes().similares(txtNombres.getText(), txtDocumento.getText());
        if (parecidos.length > 0 && !Interfaz.confirmar(this, "Ya existe un cliente con el mismo nombre ("
                + parecidos[0] + ").\n¿Registrar de todos modos con otro documento?")) {
            throw new util.ReglaNegocioException("Registro cancelado: posible cliente duplicado.");
        }
        contexto.getTaller().getClientes().crear((TipoDocumento) cmbTipo.getSelectedItem(), txtDocumento.getText(),
                txtNombres.getText(), txtTelefono.getText(), txtCorreo.getText(), txtDireccion.getText());
        Interfaz.informar(this, "Cliente registrado.");
    }

    @Override
    protected void actualizar(String clave) {
        contexto.getTaller().getClientes().actualizar(clave, (TipoDocumento) cmbTipo.getSelectedItem(),
                txtNombres.getText(), txtTelefono.getText(), txtCorreo.getText(), txtDireccion.getText());
    }

    @Override
    protected void darBaja(String clave) {
        // También se dan de baja sus vehículos
        contexto.getTaller().darBajaCliente(clave);
    }

    @Override
    protected void reactivar(String clave) {
        contexto.getTaller().reactivarCliente(clave);
        Interfaz.informar(this, "Cliente reactivado. Reactive sus vehículos desde la pestaña Vehículos.");
    }

    private void verHistorial() {
        if (getClaveActual() == null) {
            Interfaz.informar(this, "Seleccione un cliente.");
            return;
        }
        Interfaz.mostrarTexto(this, "Historial del cliente", gestores.Historiales.cliente(contexto.getTaller(),
                contexto.getTaller().getClientes().leerCualquiera(getClaveActual())));
    }

    private void verVehiculos() {
        if (getClaveActual() == null) {
            Interfaz.informar(this, "Seleccione un cliente.");
            return;
        }
        Cliente c = contexto.getTaller().getClientes().leerCualquiera(getClaveActual());
        StringBuilder sb = new StringBuilder("Cliente: " + c + "\n\n");
        Vehiculo[] vehiculos = contexto.getTaller().getVehiculos().listarPorCliente(c);
        for (Vehiculo v : vehiculos) {
            sb.append(v.getDescripcion()).append(" | ").append(v.getKilometraje()).append(" km\n");
        }
        if (vehiculos.length == 0) {
            sb.append("No tiene vehículos activos.");
        }
        Interfaz.mostrarTexto(this, "Vehículos del cliente", sb.toString());
    }
}
