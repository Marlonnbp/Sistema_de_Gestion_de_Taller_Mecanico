package vista;

import gestores.GestorModelos;
import javax.swing.*;
import modelo.Marca;
import modelo.Modelo;
import modelo.TipoVehiculo;

class PanelModelos extends PanelCrud {

    private final JComboBox<Marca> cmbMarca = new JComboBox<>();
    private final JTextField txtNombre = new JTextField();
    private final JComboBox<TipoVehiculo> cmbTipo = new JComboBox<>(TipoVehiculo.values());
    private final GestorModelos gestor;

    PanelModelos(ContextoApp contexto) {
        super(contexto, true);
        gestor = contexto.getTaller().getModelos();
        construir(new String[]{"Marca:", "Modelo / versión:", "Tipo:"},
                new JComponent[]{cmbMarca, txtNombre, cmbTipo}, "Código", "Marca", "Modelo", "Tipo", "Estado");
    }

    @Override
    protected void refrescarCombos() {
        Interfaz.llenar(cmbMarca, contexto.getTaller().getMarcas().listarActivos(), false);
    }

    @Override
    protected Object[][] filas(String criterio, boolean incluirInactivos) {
        Modelo[] lista = gestor.buscar(criterio, incluirInactivos);
        Object[][] filas = new Object[lista.length][];
        for (int i = 0; i < lista.length; i++) {
            Modelo m = lista[i];
            filas[i] = new Object[]{m.getCodigo(), m.getMarca().getNombre(), m.getNombre(), m.getTipo(),
                m.getEstadoTexto()};
        }
        return filas;
    }

    @Override
    protected void mostrar(String clave) {
        Modelo m = gestor.leerCualquiera(clave);
        Interfaz.seleccionar(cmbMarca, m.getMarca());
        txtNombre.setText(m.getNombre());
        cmbTipo.setSelectedItem(m.getTipo());
    }

    @Override
    protected void limpiarCampos() {
        txtNombre.setText("");
    }

    @Override
    protected void registrar() {
        gestor.crear((Marca) cmbMarca.getSelectedItem(), txtNombre.getText(), (TipoVehiculo) cmbTipo.getSelectedItem());
    }

    @Override
    protected void actualizar(String clave) {
        gestor.actualizar(clave, (Marca) cmbMarca.getSelectedItem(), txtNombre.getText(),
                (TipoVehiculo) cmbTipo.getSelectedItem());
    }

    @Override
    protected void darBaja(String clave) {
        contexto.getTaller().darBajaModelo(clave);
    }

    @Override
    protected void reactivar(String clave) {
        contexto.getTaller().reactivarModelo(clave);
    }
}
