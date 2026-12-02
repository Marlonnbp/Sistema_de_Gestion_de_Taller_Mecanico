package vista;

import gestores.Taller;
import java.io.IOException;
import modelo.Permiso;
import modelo.Usuario;
import persistencia.Persistencia;

/** Datos compartidos por las pantallas: el taller, la sesión y el guardado. */
public class ContextoApp {

    private final Taller taller;
    private final Persistencia archivos;
    private Usuario usuario;

    public ContextoApp(Taller taller, Persistencia archivos) {
        this.taller = taller;
        this.archivos = archivos;
    }

    public Taller getTaller() { return taller; }
    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }

    public boolean puede(Permiso permiso) {
        return usuario != null && usuario.puede(permiso);
    }

    /** Anota en la bitácora la acción del usuario en sesión. */
    public void auditar(String modulo, String detalle) {
        taller.getAuditoria().registrar(usuario == null ? null : usuario.getLogin(), modulo, detalle);
    }

    public void guardar() throws IOException {
        archivos.guardar(taller);
    }
}
