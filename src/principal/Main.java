package principal;

import gestores.Taller;
import java.io.IOException;
import java.nio.file.Path;
import javax.swing.JOptionPane;
import javax.swing.UIManager;
import persistencia.GestorArchivos;
import vista.ContextoApp;
import vista.DialogoLogin;
import vista.VentanaPrincipal;

public class Main {

    public static void main(String[] args) {
        System.out.println("Iniciando Sistema de Gestion de Taller Mecanico...");

        Taller taller = new Taller();
        // La carpeta de datos puede cambiarse con -Dtaller.datos=ruta
        GestorArchivos archivos = new GestorArchivos(Path.of(System.getProperty("taller.datos", "datos")));

        try {
            archivos.cargar(taller);
            archivos.guardar(taller);
        } catch (IOException ex) {
            System.err.println("No se pudo cargar la información: " + ex.getMessage());
            JOptionPane.showMessageDialog(null,
                    "No se pudo cargar la información. No se modificó ningún dato.\n" + ex.getMessage(),
                    "Error al iniciar", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }
        System.out.println("Carga completada.");

        java.awt.EventQueue.invokeLater(() -> iniciarSesion(new ContextoApp(taller, archivos)));
    }

    /** Muestra el inicio de sesión; al cerrar sesión se vuelve a llamar. */
    public static void iniciarSesion(ContextoApp contexto) {
        UIManager.put("OptionPane.okButtonText", "Aceptar");
        UIManager.put("OptionPane.yesButtonText", "Sí");
        UIManager.put("OptionPane.cancelButtonText", "Cancelar");
        if (!DialogoLogin.mostrar(contexto)) {
            System.exit(0);
        }
        VentanaPrincipal ventana = new VentanaPrincipal();
        ventana.iniciar(contexto, () -> iniciarSesion(contexto));
        ventana.setLocationRelativeTo(null);
        ventana.setVisible(true);
    }
}
