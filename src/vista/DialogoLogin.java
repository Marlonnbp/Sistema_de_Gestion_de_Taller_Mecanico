package vista;

import javax.swing.JComponent;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

/** Inicio de sesión con cambio obligatorio de contraseñas temporales. */
public final class DialogoLogin {

    private DialogoLogin() {
    }

    /** Devuelve true cuando hay una sesión válida; false si se cancela. */
    public static boolean mostrar(ContextoApp contexto) {
        JTextField usuario = new JTextField();
        JPasswordField clave = new JPasswordField();
        Object panel = Interfaz.formulario(new String[]{"Usuario:", "Contraseña:"},
                new JComponent[]{usuario, clave});
        while (Interfaz.aceptar(null, panel, "Taller Mecánico - Iniciar sesión")) {
            boolean ok = Interfaz.ejecutar(null, contexto, "Inicio de sesión", () -> contexto.setUsuario(
                    contexto.getTaller().getUsuarios().autenticar(usuario.getText(), new String(clave.getPassword()))));
            clave.setText("");
            if (ok && (!contexto.getUsuario().isDebeCambiarClave() || DialogoClave.mostrar(null, contexto))) {
                return true;
            }
            contexto.setUsuario(null);
        }
        return false;
    }
}
