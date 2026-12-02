package vista;

import gestores.Catalogo;
import javax.swing.*;
import modelo.*;

class PanelCatalogo extends PanelCrud {

    private final JComboBox<String> cmbTipo = new JComboBox<>(new String[]{"SERVICIO", "REPUESTO"});
    private final JTextField txtCodigo = new JTextField();
    private final JTextField txtNombre = new JTextField();
    private final JTextField txtPrecio = new JTextField();
    private final JTextField txtStock = new JTextField();
    private final JTextField txtMinimo = new JTextField();
    private final JComboBox<Proveedor> cmbProveedor = new JComboBox<>();
    private final JComboBox<Modelo> cmbCompatible = new JComboBox<>();
    private final JCheckBox chkStockBajo = new JCheckBox("Solo stock bajo");

    PanelCatalogo(ContextoApp contexto) {
        super(contexto, contexto.puede(Permiso.GESTIONAR_CATALOGO));
        cmbTipo.addActionListener(e -> habilitarRepuesto());
        cmbCompatible.setToolTipText("Vacío = repuesto universal");
        chkStockBajo.addActionListener(e -> cargarTabla());
        agregarOpcion(chkStockBajo);
        agregarBoton(Interfaz.boton("Ver repuestos alternativos", Interfaz.CELESTE, this::verAlternativos));
        if (editable) {
            agregarBoton(Interfaz.boton("Vincular alternativo", Interfaz.CELESTE, this::vincular));
            agregarBoton(Interfaz.boton("Quitar alternativo", Interfaz.CELESTE, this::desvincular));
        }
        construir(new String[]{"Tipo:", "Código:", "Nombre:", "Precio venta (S/):", "Stock:", "Stock mínimo:",
            "Proveedor:", "Modelo compatible:"},
                new JComponent[]{cmbTipo, txtCodigo, txtNombre, txtPrecio, txtStock, txtMinimo, cmbProveedor,
                    cmbCompatible},
                "Código", "Tipo", "Descripción", "Precio", "Stock", "Mínimo", "Proveedor", "Compatible con", "Estado");
        habilitarRepuesto();
    }

    private Repuesto repuestoSeleccionado() {
        if (getClaveActual() == null || !(gestor().leerCualquiera(getClaveActual()) instanceof Repuesto r)) {
            Interfaz.informar(this, "Seleccione un repuesto de la tabla.");
            return null;
        }
        return r;
    }

    private void verAlternativos() {
        Repuesto r = repuestoSeleccionado();
        if (r == null) {
            return;
        }
        StringBuilder sb = new StringBuilder("Alternativos directos de " + r.getNombre() + ":\n");
        for (Repuesto a : r.getAlternativos()) {
            sb.append("  ").append(a).append(a.isActivo() ? "" : "  (inactivo)").append("\n");
        }
        if (r.getAlternativos().length == 0) {
            sb.append("  (ninguno)\n");
        }
        Repuesto[] disponibles = gestor().buscarAlternativas(r, 1, null);
        sb.append("\nDisponibles ahora (incluye alternativos de alternativos):\n");
        for (Repuesto a : disponibles) {
            sb.append("  ").append(a).append("\n");
        }
        if (disponibles.length == 0) {
            sb.append("  (ninguno con stock)\n");
        }
        Interfaz.mostrarTexto(this, "Repuestos alternativos", sb.toString());
    }

    private void vincular() {
        Repuesto r = repuestoSeleccionado();
        if (r == null) {
            return;
        }
        Repuesto[] otros = java.util.Arrays.stream(gestor().listarRepuestos()).filter(x -> x != r && !r.tieneAlternativo(x))
                .toArray(Repuesto[]::new);
        if (otros.length == 0) {
            Interfaz.informar(this, "No hay otros repuestos para vincular.");
            return;
        }
        JComboBox<Repuesto> combo = new JComboBox<>(otros);
        if (Interfaz.aceptar(this, combo, "Alternativo de " + r.getCodigo())) {
            ejecutar("VINCULAR ALTERNATIVO " + r.getCodigo() + " <-> " + ((Repuesto) combo.getSelectedItem()).getCodigo(),
                    () -> gestor().vincularAlternativo(r.getCodigo(), ((Repuesto) combo.getSelectedItem()).getCodigo()));
        }
    }

    private void desvincular() {
        Repuesto r = repuestoSeleccionado();
        if (r == null) {
            return;
        }
        if (r.getAlternativos().length == 0) {
            Interfaz.informar(this, "El repuesto no tiene alternativos.");
            return;
        }
        JComboBox<Repuesto> combo = new JComboBox<>(r.getAlternativos());
        if (Interfaz.aceptar(this, combo, "Quitar alternativo de " + r.getCodigo())) {
            ejecutar("QUITAR ALTERNATIVO " + r.getCodigo() + " <-> " + ((Repuesto) combo.getSelectedItem()).getCodigo(),
                    () -> gestor().desvincularAlternativo(r.getCodigo(), ((Repuesto) combo.getSelectedItem()).getCodigo()));
        }
    }

    private Catalogo gestor() {
        return contexto.getTaller().getCatalogo();
    }

    private boolean esRepuesto() {
        return "REPUESTO".equals(cmbTipo.getSelectedItem());
    }

    private void habilitarRepuesto() {
        for (JComponent c : new JComponent[]{txtStock, txtMinimo, cmbProveedor, cmbCompatible}) {
            c.setEnabled(editable && esRepuesto());
        }
    }

    @Override
    protected void refrescarCombos() {
        Interfaz.llenar(cmbProveedor, contexto.getTaller().getProveedores().listarActivos(), true);
        Interfaz.llenar(cmbCompatible, contexto.getTaller().getModelos().listarActivos(), true);
    }

    @Override
    protected Object[][] filas(String criterio, boolean incluirInactivos) {
        ItemCatalogo[] lista = gestor().buscar(criterio, incluirInactivos);
        if (chkStockBajo.isSelected()) {
            lista = java.util.Arrays.stream(lista)
                    .filter(i -> i.isActivo() && i instanceof Repuesto r && r.tieneStockBajo())
                    .toArray(ItemCatalogo[]::new);
        }
        Object[][] filas = new Object[lista.length][];
        for (int i = 0; i < lista.length; i++) {
            ItemCatalogo item = lista[i];
            Object[] fila = {item.getCodigo(), item.getTipo(), item.getNombre(), Interfaz.soles(item.getPrecio()),
                "-", "-", "-", "-", item.getEstadoTexto()};
            if (item instanceof Repuesto r) {
                fila[4] = r.tieneStockBajo() ? r.getStock() + " (BAJO)" : String.valueOf(r.getStock());
                fila[5] = r.getStockMinimo();
                fila[6] = r.getProveedor() == null ? "-" : r.getProveedor().getRazonSocial();
                fila[7] = r.getModeloCompatible() == null ? "Universal" : r.getModeloCompatible().getNombreCompleto();
            }
            filas[i] = fila;
        }
        return filas;
    }

    @Override
    protected void mostrar(String clave) {
        ItemCatalogo item = gestor().leerCualquiera(clave);
        cmbTipo.setSelectedItem(item.getTipo());
        cmbTipo.setEnabled(false);
        txtCodigo.setText(item.getCodigo());
        txtCodigo.setEditable(false);
        txtNombre.setText(item.getNombre());
        txtPrecio.setText(String.valueOf(item.getPrecio()));
        if (item instanceof Repuesto r) {
            txtStock.setText(String.valueOf(r.getStock()));
            txtMinimo.setText(String.valueOf(r.getStockMinimo()));
            Interfaz.seleccionar(cmbProveedor, r.getProveedor());
            Interfaz.seleccionar(cmbCompatible, r.getModeloCompatible());
        } else {
            txtStock.setText("");
            txtMinimo.setText("");
            cmbProveedor.setSelectedItem(null);
            cmbCompatible.setSelectedItem(null);
        }
    }

    @Override
    protected void limpiarCampos() {
        for (JTextField campo : new JTextField[]{txtCodigo, txtNombre, txtPrecio, txtStock, txtMinimo}) {
            campo.setText("");
        }
        txtCodigo.setEditable(true);
        cmbTipo.setEnabled(editable);
        cmbProveedor.setSelectedItem(null);
        cmbCompatible.setSelectedItem(null);
    }

    @Override
    protected void registrar() {
        if (esRepuesto()) {
            gestor().registrarRepuesto(txtCodigo.getText(), txtNombre.getText(), txtPrecio.getText(),
                    txtStock.getText(), txtMinimo.getText(), (Proveedor) cmbProveedor.getSelectedItem(),
                    (Modelo) cmbCompatible.getSelectedItem());
        } else {
            gestor().registrarServicio(txtCodigo.getText(), txtNombre.getText(), txtPrecio.getText());
        }
        Interfaz.informar(this, "Ítem registrado.");
    }

    @Override
    protected void actualizar(String clave) {
        if (gestor().leerCualquiera(clave) instanceof Repuesto) {
            gestor().actualizarRepuesto(clave, txtNombre.getText(), txtPrecio.getText(), txtStock.getText(),
                    txtMinimo.getText(), (Proveedor) cmbProveedor.getSelectedItem(),
                    (Modelo) cmbCompatible.getSelectedItem());
        } else {
            gestor().actualizarServicio(clave, txtNombre.getText(), txtPrecio.getText());
        }
    }

    @Override
    protected void darBaja(String clave) {
        gestor().darBaja(clave);
    }

    @Override
    protected void reactivar(String clave) {
        gestor().reactivar(clave);
    }
}
