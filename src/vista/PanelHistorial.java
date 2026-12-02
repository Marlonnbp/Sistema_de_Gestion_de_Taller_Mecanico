package vista;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import modelo.EstadoOrden;
import modelo.Factura;
import modelo.MetodoPago;
import modelo.OrdenTrabajo;

/** Órdenes cerradas y emisión/consulta de comprobantes. */
class PanelHistorial extends PanelBase {

    private final JTextField txtBuscar = new JTextField(18);
    private final DefaultTableModel modelo = Interfaz.modelo("N° orden", "Estado", "N° factura", "Fecha",
            "Cliente", "Placa", "Pago", "Total (S/)");
    private final JTable tabla = Interfaz.tabla(modelo);
    private final JLabel lblTotal = new JLabel(" ");

    PanelHistorial(ContextoApp contexto) {
        super(contexto);
        JPanel cabecera = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        cabecera.add(Interfaz.boton("Emitir factura", Interfaz.AZUL, this::emitir));
        cabecera.add(Interfaz.boton("Ver comprobante", null, this::ver));
        cabecera.add(new JLabel("Buscar (cliente, placa, fecha, número o monto):"));
        cabecera.add(txtBuscar);
        cabecera.add(Interfaz.boton("Buscar", null, this::refrescar));
        txtBuscar.addActionListener(e -> refrescar());
        add(cabecera, BorderLayout.NORTH);
        add(new JScrollPane(tabla), BorderLayout.CENTER);
        add(lblTotal, BorderLayout.SOUTH);
        refrescar();
    }

    @Override
    void refrescar() {
        modelo.setRowCount(0);
        String criterio = txtBuscar.getText().trim().toLowerCase();
        double facturado = 0;
        for (OrdenTrabajo o : contexto.getTaller().getOrdenes().filtrar(x -> !x.estaActiva())) {
            Factura f = contexto.getTaller().getFacturas().buscarPorOrden(o);
            Object[] fila = {o.getCodigo(), o.getEstado(),
                f != null ? f.getNumero() : o.getEstado() == EstadoOrden.FACTURADA ? "Pendiente" : "-",
                Interfaz.fecha(f != null ? f.getFechaEmision() : o.getFechaIngreso()),
                f != null ? f.getNombreCliente() : o.getCliente().getNombres(), o.getVehiculo().getPlaca(),
                f != null ? f.getMetodoPago() : "-",
                Interfaz.soles(f != null ? f.getTotal() : o.calcularTotal())};
            String texto = (java.util.Arrays.toString(fila) + o.getCliente().getDocumento()).toLowerCase();
            if (texto.contains(criterio)) {
                modelo.addRow(fila);
                facturado += f != null ? f.getTotal() : 0;
            }
        }
        lblTotal.setText(String.format("Total facturado en la lista: S/ %.2f", facturado));
    }

    private void emitir() {
        OrdenTrabajo o = contexto.getTaller().getOrdenes().leerCualquiera(Interfaz.claveSeleccionada(tabla));
        if (o == null) {
            Interfaz.informar(this, "Seleccione una orden FACTURADA con comprobante pendiente.");
            return;
        }
        JComboBox<MetodoPago> metodo = new JComboBox<>(java.util.Arrays.copyOfRange(MetodoPago.values(), 1,
                MetodoPago.values().length));
        if (o.getEstado() == EstadoOrden.FACTURADA && contexto.getTaller().getFacturas().buscarPorOrden(o) == null
                && !Interfaz.aceptar(this, metodo, "Método de pago")) {
            return;
        }
        Factura[] emitida = new Factura[1];
        if (ejecutar("Emisión de factura", () -> emitida[0] = contexto.getTaller().getFacturas()
                .emitir(o, (MetodoPago) metodo.getSelectedItem()))) {
            refrescar();
            Interfaz.mostrarTexto(this, emitida[0].getNumero(), Reportes.comprobante(emitida[0]));
        }
    }

    private void ver() {
        OrdenTrabajo o = contexto.getTaller().getOrdenes().leerCualquiera(Interfaz.claveSeleccionada(tabla));
        Factura f = o == null ? null : contexto.getTaller().getFacturas().buscarPorOrden(o);
        if (f == null) {
            Interfaz.informar(this, "Seleccione una orden que tenga comprobante emitido.");
            return;
        }
        Interfaz.mostrarTexto(this, f.getNumero(), Reportes.comprobante(f));
    }
}
