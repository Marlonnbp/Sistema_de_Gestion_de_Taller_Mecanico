package vista;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import modelo.RegistroAuditoria;

/** Bitácora de acciones de los usuarios (solo consulta y exportación). */
class PanelAuditoria extends PanelBase {

    private static final String[] COLUMNAS = {"Código", "Fecha", "Usuario", "Módulo", "Detalle"};

    private final JTextField txtBuscar = new JTextField(20);
    private final DefaultTableModel modelo = Interfaz.modelo(COLUMNAS);
    private final JTable tabla = Interfaz.tabla(modelo);

    PanelAuditoria(ContextoApp contexto) {
        super(contexto);
        JPanel arriba = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        arriba.add(new JLabel("Buscar (usuario, módulo o detalle):"));
        arriba.add(txtBuscar);
        arriba.add(Interfaz.boton("Buscar", null, this::refrescar));
        arriba.add(Interfaz.boton("Ver todo", null, () -> {
            txtBuscar.setText("");
            refrescar();
        }));
        arriba.add(Interfaz.boton("Exportar CSV", null, this::exportar));
        txtBuscar.addActionListener(e -> refrescar());
        add(arriba, BorderLayout.NORTH);
        add(new JScrollPane(tabla), BorderLayout.CENTER);
        refrescar();
    }

    @Override
    void refrescar() {
        modelo.setRowCount(0);
        for (RegistroAuditoria r : contexto.getTaller().getAuditoria().buscar(txtBuscar.getText().trim())) {
            modelo.addRow(new Object[]{r.getCodigo(), Interfaz.fecha(r.getFecha()), r.getUsuario(), r.getModulo(),
                r.getDetalle()});
        }
    }

    private void exportar() {
        javax.swing.JFileChooser selector = new javax.swing.JFileChooser();
        selector.setSelectedFile(new java.io.File("auditoria.csv"));
        if (selector.showSaveDialog(this) != javax.swing.JFileChooser.APPROVE_OPTION) {
            return;
        }
        Object[][] datos = new Object[modelo.getRowCount()][modelo.getColumnCount()];
        for (int i = 0; i < datos.length; i++) {
            for (int j = 0; j < COLUMNAS.length; j++) {
                datos[i][j] = modelo.getValueAt(i, j);
            }
        }
        try {
            util.Exportador.csv(selector.getSelectedFile().toPath(), COLUMNAS, datos);
            Interfaz.informar(this, "Archivo exportado.");
        } catch (java.io.IOException ex) {
            javax.swing.JOptionPane.showMessageDialog(this, "No se pudo exportar: " + ex.getMessage());
        }
    }
}
