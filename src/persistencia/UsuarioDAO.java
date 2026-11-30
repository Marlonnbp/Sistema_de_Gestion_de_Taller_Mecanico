package persistencia;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import modelo.RolUsuario;
import modelo.Usuario;

public class UsuarioDAO {

    private static final String SQL_SELECT_TODOS =
            "SELECT login, nombre_completo, rol, sal, hash_clave, "
            + "debe_cambiar_clave, intentos_fallidos, bloqueado_hasta, activo "
            + "FROM usuarios";

    private static final String SQL_UPSERT =
            "INSERT INTO usuarios ("
            + "login, nombre_completo, rol, sal, hash_clave, "
            + "debe_cambiar_clave, intentos_fallidos, bloqueado_hasta, activo"
            + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) "
            + "ON DUPLICATE KEY UPDATE "
            + "nombre_completo = VALUES(nombre_completo), "
            + "rol = VALUES(rol), "
            + "sal = VALUES(sal), "
            + "hash_clave = VALUES(hash_clave), "
            + "debe_cambiar_clave = VALUES(debe_cambiar_clave), "
            + "intentos_fallidos = VALUES(intentos_fallidos), "
            + "bloqueado_hasta = VALUES(bloqueado_hasta), "
            + "activo = VALUES(activo)";

    public List<Usuario> listarTodos() throws SQLException {
        List<Usuario> lista = new ArrayList<>();

        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(SQL_SELECT_TODOS);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                String login = rs.getString("login");
                String nombre = rs.getString("nombre_completo");
                RolUsuario rol = RolUsuario.valueOf(rs.getString("rol"));
                String sal = rs.getString("sal");
                String hashClave = rs.getString("hash_clave");

                Usuario u = new Usuario(login, nombre, rol, sal, hashClave);
                u.setDebeCambiarClave(rs.getBoolean("debe_cambiar_clave"));
                u.setIntentosFallidos(rs.getInt("intentos_fallidos"));
                u.setBloqueadoHasta(rs.getLong("bloqueado_hasta"));
                u.setActivo(rs.getBoolean("activo"));

                lista.add(u);
            }
        }
        return lista;
    }

    public void guardarTodos(Usuario[] usuarios) throws SQLException {
        if (usuarios == null) {
            return;
        }

        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(SQL_UPSERT)) {

            conn.setAutoCommit(false);
            try {
                for (Usuario u : usuarios) {
                    ps.setString(1, u.getLogin());
                    ps.setString(2, u.getNombreCompleto());
                    ps.setString(3, u.getRol().name());
                    ps.setString(4, u.getSal());
                    ps.setString(5, u.getHashClave());
                    ps.setBoolean(6, u.isDebeCambiarClave());
                    ps.setInt(7, u.getIntentosFallidos());
                    ps.setLong(8, u.getBloqueadoHasta());
                    ps.setBoolean(9, u.isActivo());
                    ps.addBatch();
                }
                ps.executeBatch();
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }
}