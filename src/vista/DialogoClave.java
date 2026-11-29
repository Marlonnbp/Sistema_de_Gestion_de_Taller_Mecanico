package vista;

import java.awt.Component;
import javax.swing.JComponent;
import javax.swing.JPasswordField;

/** Cambio de la contraseña del usuario en sesión. */
final class DialogoClave {

    private DialogoClave() {
    }

    /** Devuelve true si se cambió; false si el usuario canceló. */
    static boolean mostrar(Component padre, ContextoApp contexto) {
        JPasswordField actual = new JPasswordField();
        JPasswordField nueva = new JPasswordField();
        JPasswordField repetida = new JPasswordField();
        Object panel = Interfaz.formulario(
                new String[]{"Contraseña actual:", "Nueva (8+, letras y números):", "Repetir nueva:"},
                new JComponent[]{actual, nueva, repetida});
        while (Interfaz.aceptar(padre, panel, "Cambiar contraseña")) {
            boolean ok = Interfaz.ejecutar(padre, contexto, () -> {
                String clave = new String(nueva.getPassword());
                if (!clave.equals(new String(repetida.getPassword()))) {
                    throw new util.ReglaNegocioException("Las contraseñas nuevas no coinciden.");
                }
                contexto.getTaller().getUsuarios().cambiarClave(contexto.getUsuario(),
                        new String(actual.getPassword()), clave);
            });
            if (ok) {
                Interfaz.informar(padre, "Contraseña actualizada.");
                return true;
            }
        }
        return false;
    }
}
