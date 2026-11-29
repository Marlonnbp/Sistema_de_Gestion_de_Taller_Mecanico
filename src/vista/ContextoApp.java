package vista;

import gestores.Taller;
import java.io.IOException;
import modelo.Permiso;
import modelo.Usuario;
import persistencia.GestorArchivos;

/** Datos compartidos por las pantallas: el taller, la sesión y el guardado. */
public class ContextoApp {

    private final Taller taller;
    private final GestorArchivos archivos;
    private Usuario usuario;

    public ContextoApp(Taller taller, GestorArchivos archivos) {
        this.taller = taller;
        this.archivos = archivos;
    }

    public Taller getTaller() { return taller; }
    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }

    public boolean puede(Permiso permiso) {
        return usuario != null && usuario.puede(permiso);
    }

    public void guardar() throws IOException {
        archivos.guardar(taller);
    }
}
