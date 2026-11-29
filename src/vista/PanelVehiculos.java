package vista;

import gestores.GestorVehiculos;
import javax.swing.*;
import modelo.*;

class PanelVehiculos extends PanelCrud {

    private final JTextField txtPlaca = new JTextField();
    private final JComboBox<Marca> cmbMarca = new JComboBox<>();
    private final JComboBox<Modelo> cmbModelo = new JComboBox<>();
    private final JTextField txtAnio = new JTextField();
    private final JTextField txtColor = new JTextField();
    private final JTextField txtKm = new JTextField();
    private final JTextField txtVin = new JTextField();
    private final JComboBox<TipoCombustible> cmbCombustible = new JComboBox<>(TipoCombustible.values());
    private final JComboBox<Transmision> cmbTransmision = new JComboBox<>(Transmision.values());
    private final JComboBox<Cliente> cmbPropietario = new JComboBox<>();

    PanelVehiculos(ContextoApp contexto) {
        super(contexto, contexto.puede(Permiso.GESTIONAR_VEHICULOS));
        cmbMarca.addActionListener(e -> cargarModelos());
        agregarBoton(Interfaz.boton("Historial de servicio", Interfaz.CELESTE, this::verHistorial));
        construir(new String[]{"Placa:", "Marca:", "Modelo:", "Año:", "Color:", "Kilometraje:", "VIN (opcional):",
            "Combustible:", "Transmisión:", "Propietario:"},
                new JComponent[]{txtPlaca, cmbMarca, cmbModelo, txtAnio, txtColor, txtKm, txtVin, cmbCombustible,
                    cmbTransmision, cmbPropietario},
                "Placa", "Marca", "Modelo", "Año", "Color", "Km", "Propietario", "Estado");
    }

    private GestorVehiculos gestor() {
        return contexto.getTaller().getVehiculos();
    }

    @Override
    protected void refrescarCombos() {
        Interfaz.llenar(cmbMarca, contexto.getTaller().getMarcas().listarActivos(), false);
        Interfaz.llenar(cmbPropietario, contexto.getTaller().getClientes().listarActivos(), false);
        cargarModelos();
    }

    private void cargarModelos() {
        Marca marca = (Marca) cmbMarca.getSelectedItem();
        Interfaz.llenar(cmbModelo, contexto.getTaller().getModelos().listarPorMarca(marca), false);
    }

    @Override
    protected Object[][] filas(String criterio, boolean incluirInactivos) {
        Vehiculo[] lista = gestor().buscar(criterio, incluirInactivos);
        Object[][] filas = new Object[lista.length][];
        for (int i = 0; i < lista.length; i++) {
            Vehiculo v = lista[i];
            filas[i] = new Object[]{v.getPlaca(), v.getModelo().getMarca().getNombre(), v.getModelo().getNombre(),
                v.getAnio(), v.getColor(), v.getKilometraje(), v.getPropietario().getNombres(), v.getEstadoTexto()};
        }
        return filas;
    }

    @Override
    protected void mostrar(String clave) {
        Vehiculo v = gestor().leerCualquiera(clave);
        txtPlaca.setText(v.getPlaca());
        txtPlaca.setEditable(false);
        Interfaz.seleccionar(cmbMarca, v.getModelo().getMarca());
        Interfaz.seleccionar(cmbModelo, v.getModelo());
        txtAnio.setText(String.valueOf(v.getAnio()));
        txtColor.setText(v.getColor());
        txtKm.setText(String.valueOf(v.getKilometraje()));
        txtVin.setText(v.getVin());
        cmbCombustible.setSelectedItem(v.getCombustible());
        cmbTransmision.setSelectedItem(v.getTransmision());
        Interfaz.seleccionar(cmbPropietario, v.getPropietario());
    }

    @Override
    protected void limpiarCampos() {
        for (JTextField campo : new JTextField[]{txtPlaca, txtAnio, txtColor, txtKm, txtVin}) {
            campo.setText("");
        }
        txtPlaca.setEditable(true);
    }

    @Override
    protected void registrar() {
        gestor().crear(txtPlaca.getText(), (Modelo) cmbModelo.getSelectedItem(), txtAnio.getText(), txtColor.getText(),
                txtKm.getText(), txtVin.getText(), (TipoCombustible) cmbCombustible.getSelectedItem(),
                (Transmision) cmbTransmision.getSelectedItem(), (Cliente) cmbPropietario.getSelectedItem());
        Interfaz.informar(this, "Vehículo registrado.");
    }

    @Override
    protected void actualizar(String clave) {
        Cliente propietario = (Cliente) cmbPropietario.getSelectedItem();
        contexto.getTaller().exigirCambioDeDuenoPermitido(clave, propietario);
        gestor().actualizar(clave, (Modelo) cmbModelo.getSelectedItem(), txtAnio.getText(), txtColor.getText(),
                txtKm.getText(), txtVin.getText(), (TipoCombustible) cmbCombustible.getSelectedItem(),
                (Transmision) cmbTransmision.getSelectedItem(), propietario,
                contexto.getUsuario().getRol() == RolUsuario.ADMINISTRADOR);
    }

    @Override
    protected void darBaja(String clave) {
        contexto.getTaller().darBajaVehiculo(clave);
    }

    @Override
    protected void reactivar(String clave) {
        contexto.getTaller().reactivarVehiculo(clave);
    }

    private void verHistorial() {
        if (getClaveActual() == null) {
            Interfaz.informar(this, "Seleccione un vehículo.");
            return;
        }
        Vehiculo v = gestor().leerCualquiera(getClaveActual());
        StringBuilder sb = new StringBuilder(v.getDescripcion() + "\nVIN: " + v.getVin() + "\n\n");
        OrdenTrabajo[] ordenes = contexto.getTaller().getOrdenes().historialDe(v);
        for (OrdenTrabajo o : ordenes) {
            sb.append(Reportes.orden(o)).append('\n');
        }
        if (ordenes.length == 0) {
            sb.append("Sin órdenes registradas.");
        }
        Interfaz.mostrarTexto(this, "Historial de servicio - " + v.getPlaca(), sb.toString());
    }
}
