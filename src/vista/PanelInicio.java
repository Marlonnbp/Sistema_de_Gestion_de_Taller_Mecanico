package vista;

import gestores.Historiales;
import java.awt.BorderLayout;
import java.awt.Font;
import javax.swing.JTextArea;

/** Pantalla de inicio: resumen de lo que está pasando en el taller. */
class PanelInicio extends PanelBase {

    private final JTextArea resumen = new JTextArea();

    PanelInicio(ContextoApp contexto) {
        super(contexto);
        resumen.setEditable(false);
        resumen.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 16));
        resumen.setMargin(new java.awt.Insets(16, 16, 16, 16));
        add(resumen, BorderLayout.CENTER);
        add(Interfaz.boton("Actualizar", null, this::refrescar), BorderLayout.SOUTH);
        refrescar();
    }

    @Override
    void refrescar() {
        resumen.setText("Bienvenido, " + contexto.getUsuario().getNombreCompleto() + "\n\n"
                + Historiales.resumenInicio(contexto.getTaller()));
    }
}
