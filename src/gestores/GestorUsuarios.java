package gestores;

import modelo.RolUsuario;
import modelo.Usuario;
import util.ReglaNegocioException;
import util.Seguridad;
import util.Validador;

/** Cuentas, contraseñas e inicio de sesión. */
public class GestorUsuarios extends GestorEntidades<Usuario> {

    public static final String ADMIN_INICIAL = "admin";
    public static final String CLAVE_INICIAL = "admin123";
    private static final int MAX_INTENTOS = 3;
    private static final long BLOQUEO_MS = 5 * 60 * 1000;

    public GestorUsuarios() {
        super(Usuario[]::new);
    }

    /** En la primera ejecución crea el administrador, que debe cambiar su clave. */
    public void asegurarAdministrador() {
        if (getCantidad() == 0) {
            String sal = Seguridad.generarSal();
            agregar(new Usuario(ADMIN_INICIAL, "Administrador", RolUsuario.ADMINISTRADOR, sal,
                    Seguridad.hash(CLAVE_INICIAL, sal)));
        }
    }

    public Usuario crear(String login, String nombre, RolUsuario rol, String claveTemporal) {
        String id = Validador.requerido(login, "Usuario").toLowerCase();
        if (!id.matches("[a-z][a-z0-9._-]{2,19}")) {
            throw new ReglaNegocioException("El usuario debe tener de 3 a 20 caracteres, empezar con letra "
                    + "y usar solo letras, números, punto, guion o guion bajo.");
        }
        exigirClaveLibre(id);
        String nombreValido = Validador.requerido(nombre, "Nombre completo");
        exigirRol(rol);
        validarClave(id, claveTemporal);
        String sal = Seguridad.generarSal();
        Usuario nuevo = new Usuario(id, nombreValido, rol, sal, Seguridad.hash(claveTemporal, sal));
        agregar(nuevo);
        return nuevo;
    }

    public void actualizar(String login, String nombre, RolUsuario rol, Usuario actor) {
        Usuario u = obtener(login);
        String nombreValido = Validador.requerido(nombre, "Nombre completo");
        exigirRol(rol);
        if (u.getRol() != rol) {
            if (u == actor) {
                throw new ReglaNegocioException("No puede cambiar su propio rol.");
            }
            exigirOtroAdministrador(u);
        }
        u.setNombreCompleto(nombreValido);
        u.setRol(rol);
    }

    public void darBaja(String login, Usuario actor) {
        Usuario u = obtener(login);
        if (u == actor) {
            throw new ReglaNegocioException("No puede dar de baja su propia cuenta.");
        }
        exigirOtroAdministrador(u);
        u.setActivo(false);
    }

    public void reactivar(String login) {
        Usuario u = leerCualquiera(login);
        if (u == null || u.isActivo()) {
            throw new ReglaNegocioException("Seleccione un usuario inactivo.");
        }
        u.setActivo(true);
        desbloquear(u);
    }

    /** El administrador asigna una clave temporal y desbloquea la cuenta. */
    public void restablecerClave(String login, String claveTemporal) {
        Usuario u = obtener(login);
        validarClave(u.getLogin(), claveTemporal);
        guardarClave(u, claveTemporal);
        u.setDebeCambiarClave(true);
        desbloquear(u);
    }

    public void cambiarClave(Usuario u, String actual, String nueva) {
        if (!Seguridad.verificar(actual, u.getSal(), u.getHashClave())) {
            throw new ReglaNegocioException("La contraseña actual no es correcta.");
        }
        if (actual.equals(nueva)) {
            throw new ReglaNegocioException("La contraseña nueva debe ser distinta de la actual.");
        }
        validarClave(u.getLogin(), nueva);
        guardarClave(u, nueva);
        u.setDebeCambiarClave(false);
    }

    /** Tras 3 intentos fallidos la cuenta se bloquea 5 minutos. */
    public Usuario autenticar(String login, String clave) {
        Usuario u = leer(login);
        if (u == null) {
            throw new ReglaNegocioException("Usuario o contraseña incorrectos.");
        }
        if (u.estaBloqueado()) {
            throw new ReglaNegocioException("Cuenta bloqueada temporalmente. Intente en unos minutos "
                    + "o pida al administrador que restablezca su contraseña.");
        }
        if (!Seguridad.verificar(clave, u.getSal(), u.getHashClave())) {
            u.setIntentosFallidos(u.getIntentosFallidos() + 1);
            if (u.getIntentosFallidos() >= MAX_INTENTOS) {
                u.setIntentosFallidos(0);
                u.setBloqueadoHasta(System.currentTimeMillis() + BLOQUEO_MS);
                throw new ReglaNegocioException("Demasiados intentos. La cuenta quedó bloqueada 5 minutos.");
            }
            throw new ReglaNegocioException("Usuario o contraseña incorrectos.");
        }
        desbloquear(u);
        return u;
    }

    /** El administrador levanta el bloqueo por intentos fallidos sin cambiar la clave. */
    public void desbloquearCuenta(String login) {
        Usuario u = obtener(login);
        if (!u.estaBloqueado() && u.getIntentosFallidos() == 0) {
            throw new ReglaNegocioException("La cuenta no está bloqueada.");
        }
        desbloquear(u);
    }

    private void desbloquear(Usuario u) {
        u.setIntentosFallidos(0);
        u.setBloqueadoHasta(0);
    }

    private void guardarClave(Usuario u, String clave) {
        String sal = Seguridad.generarSal();
        u.setCredencial(sal, Seguridad.hash(clave, sal));
    }

    private void validarClave(String login, String clave) {
        if (clave == null || clave.length() < 8 || !clave.matches(".*[A-Za-z].*") || !clave.matches(".*[0-9].*")) {
            throw new ReglaNegocioException("La contraseña debe tener al menos 8 caracteres, con letras y números.");
        }
        if (clave.equalsIgnoreCase(login)) {
            throw new ReglaNegocioException("La contraseña no puede ser igual al usuario.");
        }
    }

    private void exigirRol(RolUsuario rol) {
        if (rol == null) {
            throw new ReglaNegocioException("Seleccione un rol.");
        }
    }

    private void exigirOtroAdministrador(Usuario u) {
        if (u.getRol() == RolUsuario.ADMINISTRADOR && filtrar(x -> x.isActivo()
                && x.getRol() == RolUsuario.ADMINISTRADOR && x != u).length == 0) {
            throw new ReglaNegocioException("Debe quedar al menos un administrador activo.");
        }
    }
}
