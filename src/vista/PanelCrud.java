package vista;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

/**
 * Plantilla de mantenimiento: buscador, orden, exportación CSV, formulario, tabla y los botones
 * Registrar, Actualizar, Dar de baja, Reactivar y Limpiar. Cada operación queda en la auditoría.
 */
abstract class PanelCrud extends PanelBase {

    protected final JTextField txtBuscar = new JTextField(18);
    protected final JCheckBox chkInactivos = new JCheckBox("Ver inactivos");
    protected final boolean editable;
    protected JTable tabla;
    private DefaultTableModel modelo;
    private String claveActual;
    private String[] nombresColumnas;
    private final JComboBox<String> cmbOrden = new JComboBox<>();
    private final JPanel botonesExtra = new JPanel(new GridLayout(0, 1, 6, 6));

    PanelCrud(ContextoApp contexto, boolean editable) {
        super(contexto);
        this.editable = editable;
    }

    /** Las subclases lo llaman al final de su constructor. */
    protected void construir(String[] etiquetas, JComponent[] campos, String... columnas) {
        JPanel cabecera = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        cabecera.add(new JLabel("Buscar:"));
        cabecera.add(txtBuscar);
        cabecera.add(Interfaz.boton("Buscar", null, this::cargarTabla));
        cabecera.add(Interfaz.boton("Ver todos", null, () -> {
            txtBuscar.setText("");
            cargarTabla();
        }));
        cabecera.add(chkInactivos);
        cabecera.add(new JLabel("Ordenar por:"));
        cabecera.add(cmbOrden);
        cabecera.add(Interfaz.boton("Exportar CSV", null, this::exportarCsv));
        txtBuscar.addActionListener(e -> cargarTabla());
        chkInactivos.addActionListener(e -> cargarTabla());
        add(cabecera, BorderLayout.NORTH);

        nombresColumnas = columnas;
        cmbOrden.addItem("(sin orden)");
        for (String columna : columnas) {
            cmbOrden.addItem(columna);
            cmbOrden.addItem(columna + " (desc.)");
        }

        JPanel botones = new JPanel(new GridLayout(0, 2, 6, 6));
        botones.setBorder(BorderFactory.createEmptyBorder(10, 6, 6, 6));
        JButton registrar = Interfaz.boton("Registrar", Interfaz.VERDE, () -> operar("REGISTRAR", () -> {
            registrar();
            limpiar();
        }));
        JButton actualizar = Interfaz.boton("Actualizar", Interfaz.AZUL, () -> conSeleccion("ACTUALIZAR", clave -> {
            actualizar(clave);
            Interfaz.informar(this, "Datos actualizados.");
        }));
        JButton baja = Interfaz.boton("Dar de baja", Interfaz.ROJO, () -> conSeleccion("BAJA", clave -> {
            if (Interfaz.confirmar(this, "¿Dar de baja el registro " + clave + "?")) {
                darBaja(clave);
                limpiar();
            }
        }));
        JButton reactivar = Interfaz.boton("Reactivar", null, () -> conSeleccion("REACTIVAR", this::reactivar));
        botones.add(registrar);
        botones.add(actualizar);
        botones.add(baja);
        botones.add(reactivar);
        botones.add(Interfaz.boton("Limpiar", null, this::limpiar));

        // Sin permiso de edición el formulario queda solo para consulta
        for (JComponent campo : campos) {
            campo.setEnabled(editable);
        }

        JPanel lateral = new JPanel();
        lateral.setLayout(new BoxLayout(lateral, BoxLayout.Y_AXIS));
        lateral.add(Interfaz.formulario(etiquetas, campos));
        if (editable) {
            lateral.add(botones);
        }
        botonesExtra.setBorder(BorderFactory.createEmptyBorder(0, 6, 6, 6));
        lateral.add(botonesExtra);
        JPanel contenedor = new JPanel(new BorderLayout());
        contenedor.add(lateral, BorderLayout.NORTH);
        JScrollPane scrollFormulario = new JScrollPane(contenedor);
        scrollFormulario.setBorder(BorderFactory.createTitledBorder("Datos"));
        scrollFormulario.setPreferredSize(new java.awt.Dimension(360, 0));
        if (editable || botonesExtra.getComponentCount() > 0) {
            add(scrollFormulario, BorderLayout.WEST);
        }

        modelo = Interfaz.modelo(columnas);
        cmbOrden.addActionListener(e -> cargarTabla());
        tabla = Interfaz.tabla(modelo);
        tabla.getSelectionModel().addListSelectionListener(e -> {
            String clave = Interfaz.claveSeleccionada(tabla);
            if (!e.getValueIsAdjusting() && clave != null) {
                claveActual = clave;
                mostrar(clave);
            }
        });
        add(new JScrollPane(tabla), BorderLayout.CENTER);
        refrescar();
    }

    protected void agregarBoton(JButton boton) {
        botonesExtra.add(boton);
    }

    protected void agregarOpcion(JCheckBox opcion) {
        botonesExtra.add(opcion);
    }

    protected String getClaveActual() {
        return claveActual;
    }

    /** Si la operación falla se conserva lo escrito para poder corregirlo. */
    private void operar(String detalle, Runnable operacion) {
        if (ejecutar(detalle, operacion)) {
            refrescar();
        }
    }

    protected void conSeleccion(java.util.function.Consumer<String> accion) {
        conSeleccion(null, accion);
    }

    /** Con detalle, la acción queda en la auditoría junto con la clave del registro. */
    protected void conSeleccion(String detalle, java.util.function.Consumer<String> accion) {
        if (claveActual == null) {
            Interfaz.informar(this, "Seleccione primero un registro de la tabla.");
            return;
        }
        String clave = claveActual;
        operar(detalle == null ? null : detalle + " " + clave, () -> accion.accept(clave));
    }

    /** Recarga la tabla y mantiene la selección; si el registro ya no aparece, limpia el formulario. */
    void cargarTabla() {
        String anterior = claveActual;
        modelo.setRowCount(0);
        claveActual = null;
        for (Object[] fila : ordenar(filas(txtBuscar.getText().trim(), chkInactivos.isSelected()))) {
            modelo.addRow(fila);
        }
        if (anterior == null) {
            return;
        }
        for (int i = 0; i < tabla.getRowCount(); i++) {
            if (anterior.equals(tabla.getValueAt(i, 0).toString())) {
                tabla.setRowSelectionInterval(i, i);
                return;
            }
        }
        limpiarCampos();
    }

    /** Ordena las filas con el MergeSort propio (estable) según la columna elegida. */
    private Object[][] ordenar(Object[][] filas) {
        int opcion = cmbOrden.getSelectedIndex();
        if (opcion <= 0) {
            return filas;
        }
        int columna = (opcion - 1) / 2;
        boolean descendente = (opcion - 1) % 2 == 1;
        java.util.Comparator<Object[]> orden = (a, b) -> compararCeldas(a[columna], b[columna]);
        return estructuras.Ordenador.mergeSort(filas, descendente ? orden.reversed() : orden);
    }

    /** Números por valor, el resto como texto sin distinguir mayúsculas. */
    static int compararCeldas(Object a, Object b) {
        String x = String.valueOf(a).replace(" (BAJO)", "").trim();
        String y = String.valueOf(b).replace(" (BAJO)", "").trim();
        try {
            return Double.compare(Double.parseDouble(x), Double.parseDouble(y));
        } catch (NumberFormatException ex) {
            return x.compareToIgnoreCase(y);
        }
    }

    /** Exporta lo que se ve en la tabla (con el filtro y orden actuales) a un archivo CSV. */
    private void exportarCsv() {
        JFileChooser selector = new JFileChooser();
        selector.setSelectedFile(new java.io.File(getClass().getSimpleName().replace("Panel", "").toLowerCase() + ".csv"));
        if (selector.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Object[][] datos = new Object[modelo.getRowCount()][];
        for (int i = 0; i < datos.length; i++) {
            datos[i] = new Object[modelo.getColumnCount()];
            for (int j = 0; j < datos[i].length; j++) {
                datos[i][j] = modelo.getValueAt(i, j);
            }
        }
        try {
            util.Exportador.csv(selector.getSelectedFile().toPath(), nombresColumnas, datos);
            Interfaz.informar(this, "Archivo exportado: " + selector.getSelectedFile().getName());
        } catch (java.io.IOException ex) {
            JOptionPane.showMessageDialog(this, "No se pudo exportar: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    @Override
    void refrescar() {
        refrescarCombos();
        cargarTabla();
    }

    protected void limpiar() {
        claveActual = null;
        tabla.clearSelection();
        limpiarCampos();
    }

    /** Recarga las listas desplegables que dependan de otros módulos. */
    protected void refrescarCombos() {
    }

    protected abstract Object[][] filas(String criterio, boolean incluirInactivos);

    protected abstract void mostrar(String clave);

    protected abstract void limpiarCampos();

    protected abstract void registrar();

    protected abstract void actualizar(String clave);

    protected abstract void darBaja(String clave);

    protected abstract void reactivar(String clave);
}
