package vista;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import util.ReglaNegocioException;

/** Componentes y diálogos comunes a todas las pantallas. */
final class Interfaz {

    static final Color VERDE = new Color(25, 120, 55);
    static final Color AZUL = new Color(0, 95, 190);
    static final Color ROJO = new Color(185, 35, 50);
    static final Color CELESTE = new Color(15, 110, 125);

    private Interfaz() {
    }

    static JButton boton(String texto, Color fondo, Runnable accion) {
        JButton b = new JButton(texto);
        if (fondo != null) {
            b.setBackground(fondo);
            b.setForeground(Color.WHITE);
        }
        b.addActionListener(e -> accion.run());
        return b;
    }

    static DefaultTableModel modelo(String... columnas) {
        return new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int fila, int columna) {
                return false;
            }
        };
    }

    static JTable tabla(DefaultTableModel modelo) {
        JTable t = new JTable(modelo);
        t.setRowHeight(24);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.setAutoCreateRowSorter(true);
        t.getTableHeader().setReorderingAllowed(false);
        return t;
    }

    /** Valor de la primera columna (la clave) de la fila seleccionada, o null. */
    static String claveSeleccionada(JTable tabla) {
        int fila = tabla.getSelectedRow();
        return fila < 0 ? null : tabla.getModel().getValueAt(tabla.convertRowIndexToModel(fila), 0).toString();
    }

    /** Formulario de dos columnas: etiqueta y campo. */
    static JPanel formulario(String[] etiquetas, JComponent[] campos) {
        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 6, 4, 6);
        g.fill = GridBagConstraints.HORIZONTAL;
        for (int i = 0; i < campos.length; i++) {
            g.gridy = i;
            g.gridx = 0;
            g.weightx = 0;
            panel.add(new JLabel(etiquetas[i]), g);
            g.gridx = 1;
            g.weightx = 1;
            campos[i].setPreferredSize(new Dimension(190, campos[i].getPreferredSize().height));
            panel.add(campos[i], g);
        }
        return panel;
    }

    static boolean aceptar(Component padre, Object contenido, String titulo) {
        return JOptionPane.showConfirmDialog(padre, contenido, titulo, JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION;
    }

    static boolean confirmar(Component padre, String pregunta) {
        return JOptionPane.showConfirmDialog(padre, pregunta, "Confirmar", JOptionPane.YES_NO_OPTION)
                == JOptionPane.YES_OPTION;
    }

    static void informar(Component padre, String mensaje) {
        JOptionPane.showMessageDialog(padre, mensaje, "Taller", JOptionPane.INFORMATION_MESSAGE);
    }

    static void mostrarTexto(Component padre, String titulo, String texto) {
        JTextArea area = new JTextArea(texto, 22, 62);
        area.setFont(new java.awt.Font(java.awt.Font.MONOSPACED, java.awt.Font.PLAIN, 12));
        area.setEditable(false);
        area.setCaretPosition(0);
        JOptionPane.showMessageDialog(padre, new JScrollPane(area), titulo, JOptionPane.PLAIN_MESSAGE);
    }

    /**
     * Ejecuta una operación mostrando las reglas incumplidas y guarda en disco.
     * Devuelve true si la operación se realizó.
     */
    static boolean ejecutar(Component padre, ContextoApp contexto, Runnable operacion) {
        return ejecutar(padre, contexto, null, operacion);
    }

    /** Si se indica detalle y la operación se realiza, queda registrada en la auditoría. */
    static boolean ejecutar(Component padre, ContextoApp contexto, String detalle, Runnable operacion) {
        boolean realizada = false;
        try {
            operacion.run();
            realizada = true;
            if (detalle != null && contexto.getUsuario() != null) {
                String modulo = padre == null ? "Sesión" : padre.getClass().getSimpleName().replace("Panel", "");
                contexto.auditar(modulo, detalle);
            }
        } catch (ReglaNegocioException ex) {
            JOptionPane.showMessageDialog(padre, ex.getMessage(), "No se pudo completar", JOptionPane.WARNING_MESSAGE);
        }
        try {
            contexto.guardar();
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(padre, "No se pudo guardar en disco: " + ex.getMessage(),
                    "Error al guardar", JOptionPane.ERROR_MESSAGE);
        }
        return realizada;
    }

    static String fecha(Date fecha) {
        return new SimpleDateFormat("dd/MM/yyyy HH:mm").format(fecha);
    }

    static String soles(double monto) {
        return String.format("%.2f", monto);
    }

    /** Selecciona la opción; si ya no está disponible, deja el combo vacío para no mostrar otra. */
    static <T> void seleccionar(JComboBox<T> combo, T opcion) {
        boolean disponible = ((DefaultComboBoxModel<T>) combo.getModel()).getIndexOf(opcion) >= 0;
        combo.setSelectedItem(disponible ? opcion : null);
    }

    /** Recarga un combo conservando la selección. */
    static <T> void llenar(JComboBox<T> combo, T[] opciones, boolean incluirVacio) {
        Object anterior = combo.getSelectedItem();
        DefaultComboBoxModel<T> modelo = new DefaultComboBoxModel<>();
        if (incluirVacio) {
            modelo.addElement(null);
        }
        for (T opcion : opciones) {
            modelo.addElement(opcion);
        }
        combo.setModel(modelo);
        if (anterior != null && modelo.getIndexOf(anterior) >= 0) {
            combo.setSelectedItem(anterior);
        }
    }
}
