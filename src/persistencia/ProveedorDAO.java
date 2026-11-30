package persistencia;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import modelo.Proveedor;

public class ProveedorDAO {

    private static final String SQL_SELECT_TODOS =
            "SELECT ruc, razon_social, contacto, telefono, correo, direccion, activo "
            + "FROM proveedores";

    private static final String SQL_UPSERT =
            "INSERT INTO proveedores ("
            + "ruc, razon_social, contacto, telefono, correo, direccion, activo"
            + ") VALUES (?, ?, ?, ?, ?, ?, ?) "
            + "ON DUPLICATE KEY UPDATE "
            + "razon_social = VALUES(razon_social), "
            + "contacto = VALUES(contacto), "
            + "telefono = VALUES(telefono), "
            + "correo = VALUES(correo), "
            + "direccion = VALUES(direccion), "
            + "activo = VALUES(activo)";

    public List<Proveedor> listarTodos() throws SQLException {
        List<Proveedor> lista = new ArrayList<>();

        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(SQL_SELECT_TODOS);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                String ruc = rs.getString("ruc");
                String razonSocial = rs.getString("razon_social");
                String contacto = rs.getString("contacto");
                String telefono = rs.getString("telefono");
                String correo = rs.getString("correo");
                String direccion = rs.getString("direccion");

                Proveedor p = new Proveedor(
                        ruc,
                        razonSocial,
                        contacto == null ? "" : contacto,
                        telefono == null ? "" : telefono,
                        correo == null ? "" : correo,
                        direccion == null ? "" : direccion
                );
                p.setActivo(rs.getBoolean("activo"));
                lista.add(p);
            }
        }
        return lista;
    }

    public void guardarTodos(Proveedor[] proveedores) throws SQLException {
        if (proveedores == null) {
            return;
        }

        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(SQL_UPSERT)) {

            conn.setAutoCommit(false);
            try {
                for (Proveedor p : proveedores) {
                    ps.setString(1, p.getRuc());
                    ps.setString(2, p.getRazonSocial());
                    ps.setString(3, p.getContacto());
                    ps.setString(4, p.getTelefono());
                    ps.setString(5, p.getCorreo());
                    ps.setString(6, p.getDireccion());
                    ps.setBoolean(7, p.isActivo());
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