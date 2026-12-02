package principal;

import gestores.Taller;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.swing.JOptionPane;
import javax.swing.UIManager;
import persistencia.GestorArchivos;
import persistencia.GestorBD;
import persistencia.Persistencia;
import vista.ContextoApp;
import vista.DialogoLogin;
import vista.VentanaPrincipal;

public class Main {

    public static void main(String[] args) {
        System.out.println("Iniciando Sistema de Gestion de Taller Mecanico...");

        Taller taller = new Taller();
        // La carpeta de datos puede cambiarse con -Dtaller.datos=ruta
        Path carpeta = Path.of(System.getProperty("taller.datos", "datos"));
        // -Dtaller.almacenamiento=archivos usa los .txt en lugar de la base de datos SQLite
        boolean usarArchivos = System.getProperty("taller.almacenamiento", "bd").equalsIgnoreCase("archivos");

        Persistencia almacen;
        try {
            if (usarArchivos) {
                almacen = new GestorArchivos(carpeta);
                almacen.cargar(taller);
                almacen.guardar(taller);
            } else {
                almacen = iniciarBaseDeDatos(taller, carpeta);
            }
        } catch (IOException ex) {
            System.err.println("No se pudo cargar la información: " + ex.getMessage());
            JOptionPane.showMessageDialog(null,
                    "No se pudo cargar la información. No se modificó ningún dato.\n" + ex.getMessage(),
                    "Error al iniciar", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
            return;
        }
        System.out.println("Carga completada (" + (usarArchivos ? "archivos" : "base de datos SQLite") + ").");

        Persistencia usado = almacen;
        java.awt.EventQueue.invokeLater(() -> iniciarSesion(new ContextoApp(taller, usado)));
    }

    /**
     * Abre datos/taller.db. Si la base está vacía y existen archivos .txt de versiones anteriores,
     * los importa una sola vez (migración automática).
     */
    private static Persistencia iniciarBaseDeDatos(Taller taller, Path carpeta) throws IOException {
        GestorBD bd = new GestorBD(carpeta.resolve("taller.db"));
        if (bd.estaVacia() && hayArchivosTxt(carpeta)) {
            System.out.println("Migrando los datos de los archivos .txt a la base de datos...");
            GestorArchivos antiguo = new GestorArchivos(carpeta);
            antiguo.cargar(taller);
            bd.guardar(taller);
            System.out.println("Migración completada. Los .txt se conservan como respaldo.");
        } else {
            bd.cargar(taller);
            bd.guardar(taller);
        }
        return bd;
    }

    private static boolean hayArchivosTxt(Path carpeta) {
        return Files.exists(carpeta.resolve("usuarios.txt")) || Files.exists(carpeta.resolve("clientes.txt"));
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
