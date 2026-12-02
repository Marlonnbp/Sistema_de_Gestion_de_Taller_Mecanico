package vista;

import java.awt.BorderLayout;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import modelo.Compra;
import modelo.Proveedor;
import modelo.Repuesto;

/** Ingreso de repuestos comprados a proveedores. */
class PanelCompras extends PanelBase {

    private final JComboBox<Proveedor> cmbProveedor = new JComboBox<>();
    private final JComboBox<Repuesto> cmbRepuesto = new JComboBox<>();
    private final JTextField txtCantidad = new JTextField();
    private final JTextField txtCosto = new JTextField();
    private final JTextField txtDocumento = new JTextField();
    private final DefaultTableModel modelo = Interfaz.modelo("N°", "Fecha", "Proveedor", "Repuesto", "Cantidad",
            "Costo unit.", "Total", "Documento", "Usuario");

    PanelCompras(ContextoApp contexto) {
        super(contexto);
        JPanel formulario = Interfaz.formulario(
                new String[]{"Proveedor:", "Repuesto:", "Cantidad:", "Costo unitario (S/):", "Guía / factura:"},
                new JComponent[]{cmbProveedor, cmbRepuesto, txtCantidad, txtCosto, txtDocumento});
        JPanel lateral = new JPanel(new BorderLayout(6, 10));
        lateral.add(formulario, BorderLayout.NORTH);
        JPanel contenedorBoton = new JPanel(new BorderLayout());
        contenedorBoton.add(Interfaz.boton("Registrar ingreso", Interfaz.VERDE, this::registrar), BorderLayout.NORTH);
        lateral.add(contenedorBoton, BorderLayout.CENTER);
        lateral.setBorder(BorderFactory.createTitledBorder("Nueva compra"));
        lateral.setPreferredSize(new java.awt.Dimension(380, 0));
        add(lateral, BorderLayout.WEST);
        add(new JScrollPane(Interfaz.tabla(modelo)), BorderLayout.CENTER);
        refrescar();
    }

    private void registrar() {
        boolean ok = ejecutar("Registro de compra", () -> contexto.getTaller().getCompras().registrar(
                (Proveedor) cmbProveedor.getSelectedItem(), (Repuesto) cmbRepuesto.getSelectedItem(),
                txtCantidad.getText(), txtCosto.getText(), txtDocumento.getText(), contexto.getUsuario().getLogin()));
        if (ok) {
            txtCantidad.setText("");
            txtCosto.setText("");
            txtDocumento.setText("");
            Interfaz.informar(this, "Compra registrada y stock actualizado.");
            refrescar();
        }
    }

    @Override
    void refrescar() {
        Interfaz.llenar(cmbProveedor, contexto.getTaller().getProveedores().listarActivos(), false);
        Interfaz.llenar(cmbRepuesto, contexto.getTaller().getCatalogo().listarRepuestos(), false);
        modelo.setRowCount(0);
        for (Compra c : contexto.getTaller().getCompras().listarTodos()) {
            modelo.addRow(new Object[]{c.getNumero(), Interfaz.fecha(c.getFecha()), c.getProveedor().getRazonSocial(),
                c.getRepuesto().getCodigo() + " " + c.getRepuesto().getNombre(), c.getCantidad(),
                Interfaz.soles(c.getCostoUnitario()), Interfaz.soles(c.getTotal()), c.getDocumentoReferencia(),
                c.getUsuario()});
        }
    }
}
