package vista;

import javax.swing.BorderFactory;
import javax.swing.JPanel;

/** Pantalla de una pestaña; se refresca cada vez que se muestra. */
abstract class PanelBase extends JPanel {

    protected final ContextoApp contexto;

    PanelBase(ContextoApp contexto) {
        super(new java.awt.BorderLayout(10, 10));
        this.contexto = contexto;
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
    }

    abstract void refrescar();

    protected boolean ejecutar(Runnable operacion) {
        return Interfaz.ejecutar(this, contexto, operacion);
    }
}
