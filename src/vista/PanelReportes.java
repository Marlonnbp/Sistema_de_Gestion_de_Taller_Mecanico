package vista;

import gestores.Estadisticas;
import java.awt.BorderLayout;
import java.awt.Font;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

/** Reportes y estadísticas del taller. */
class PanelReportes extends PanelBase {

    private static final String[] REPORTES = {
        "Cola de órdenes en espera", "Ingresos por mes", "Repuestos más usados",
        "Stock bajo", "Carga de mecánicos", "Comparador de precios de proveedores"
    };

    private final JComboBox<String> selector = new JComboBox<>(REPORTES);
    private final JTextArea salida = new JTextArea();

    PanelReportes(ContextoApp contexto) {
        super(contexto);
        salida.setEditable(false);
        salida.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        JPanel arriba = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT));
        arriba.add(new javax.swing.JLabel("Reporte:"));
        arriba.add(selector);
        add(arriba, BorderLayout.NORTH);
        add(new JScrollPane(salida), BorderLayout.CENTER);
        selector.addActionListener(e -> refrescar());
    }

    @Override
    void refrescar() {
        var t = contexto.getTaller();
        salida.setText(switch (selector.getSelectedIndex()) {
            case 0 -> Estadisticas.reporteColaEspera(t);
            case 1 -> Estadisticas.reporteIngresosPorMes(t);
            case 2 -> Estadisticas.reporteRepuestosMasUsados(t);
            case 3 -> Estadisticas.reporteStockBajo(t);
            case 4 -> Estadisticas.reporteCargaMecanicos(t);
            default -> gestores.Historiales.compararProveedores(t);
        });
        salida.setCaretPosition(0);
    }
}
