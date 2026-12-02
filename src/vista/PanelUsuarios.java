package vista;

import gestores.GestorUsuarios;
import javax.swing.*;
import modelo.RolUsuario;
import modelo.Usuario;

class PanelUsuarios extends PanelCrud {

    private final JTextField txtLogin = new JTextField();
    private final JTextField txtNombre = new JTextField();
    private final JComboBox<RolUsuario> cmbRol = new JComboBox<>(RolUsuario.values());
    private final JPasswordField txtClave = new JPasswordField();
    private final GestorUsuarios gestor;

    PanelUsuarios(ContextoApp contexto) {
        super(contexto, true);
        gestor = contexto.getTaller().getUsuarios();
        agregarBoton(Interfaz.boton("Desbloquear cuenta", Interfaz.CELESTE, () -> conSeleccion("DESBLOQUEAR", login -> {
            gestor.desbloquearCuenta(login);
            Interfaz.informar(this, "Cuenta desbloqueada.");
        })));
        agregarBoton(Interfaz.boton("Restablecer contraseña", Interfaz.CELESTE, () -> conSeleccion("RESTABLECER CLAVE", login -> {
            gestor.restablecerClave(login, new String(txtClave.getPassword()));
            txtClave.setText("");
            Interfaz.informar(this, "Contraseña temporal asignada. Se pedirá cambiarla al ingresar.");
        })));
        construir(new String[]{"Usuario:", "Nombre completo:", "Rol:", "Clave temporal:"},
                new JComponent[]{txtLogin, txtNombre, cmbRol, txtClave},
                "Usuario", "Nombre completo", "Rol", "Estado");
    }

    @Override
    protected Object[][] filas(String criterio, boolean incluirInactivos) {
        String texto = criterio.toLowerCase();
        Usuario[] lista = gestor.filtrar(u -> (incluirInactivos || u.isActivo())
                && (u.getLogin().contains(texto) || u.getNombreCompleto().toLowerCase().contains(texto)));
        Object[][] filas = new Object[lista.length][];
        for (int i = 0; i < lista.length; i++) {
            Usuario u = lista[i];
            filas[i] = new Object[]{u.getLogin(), u.getNombreCompleto(), u.getRol(),
                u.isActivo() && u.estaBloqueado() ? "Bloqueado" : u.getEstadoTexto()};
        }
        return filas;
    }

    @Override
    protected void mostrar(String clave) {
        Usuario u = gestor.leerCualquiera(clave);
        txtLogin.setText(u.getLogin());
        txtLogin.setEditable(false);
        txtNombre.setText(u.getNombreCompleto());
        cmbRol.setSelectedItem(u.getRol());
        txtClave.setText("");
    }

    @Override
    protected void limpiarCampos() {
        txtLogin.setText("");
        txtLogin.setEditable(true);
        txtNombre.setText("");
        txtClave.setText("");
        cmbRol.setSelectedIndex(0);
    }

    @Override
    protected void registrar() {
        gestor.crear(txtLogin.getText(), txtNombre.getText(), (RolUsuario) cmbRol.getSelectedItem(),
                new String(txtClave.getPassword()));
        Interfaz.informar(this, "Usuario creado. Deberá cambiar su contraseña al ingresar.");
    }

    @Override
    protected void actualizar(String clave) {
        contexto.getTaller().actualizarUsuario(clave, txtNombre.getText(), (RolUsuario) cmbRol.getSelectedItem(),
                contexto.getUsuario());
    }

    @Override
    protected void darBaja(String clave) {
        contexto.getTaller().darBajaUsuario(clave, contexto.getUsuario());
    }

    @Override
    protected void reactivar(String clave) {
        gestor.reactivar(clave);
    }
}
