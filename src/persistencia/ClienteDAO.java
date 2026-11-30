package persistencia;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import modelo.Cliente;
import modelo.TipoDocumento;

public class ClienteDAO {

    private static final String SQL_SELECT_TODOS =
            "SELECT documento, tipo_documento, nombres, telefono, correo, "
            + "direccion, fecha_registro, activo FROM clientes";

    private static final String SQL_UPSERT =
            "INSERT INTO clientes ("
            + "documento, tipo_documento, nombres, telefono, correo, "
            + "direccion, fecha_registro, activo"
            + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?) "
            + "ON DUPLICATE KEY UPDATE "
            + "tipo_documento = VALUES(tipo_documento), "
            + "nombres = VALUES(nombres), "
            + "telefono = VALUES(telefono), "
            + "correo = VALUES(correo), "
            + "direccion = VALUES(direccion), "
            + "fecha_registro = VALUES(fecha_registro), "
            + "activo = VALUES(activo)";

    public List<Cliente> listarTodos() throws SQLException {
        List<Cliente> lista = new ArrayList<>();

        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(SQL_SELECT_TODOS);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                String documento = rs.getString("documento");
                TipoDocumento tipo = TipoDocumento.valueOf(rs.getString("tipo_documento"));
                String nombres = rs.getString("nombres");
                String telefono = rs.getString("telefono");
                String correo = rs.getString("correo");
                String direccion = rs.getString("direccion");

                Cliente c = new Cliente(tipo, documento, nombres, telefono,
                        correo == null ? "" : correo,
                        direccion == null ? "" : direccion);

                Timestamp ts = rs.getTimestamp("fecha_registro");
                if (ts != null) {
                    c.setFechaRegistro(new Date(ts.getTime()));
                }
                c.setActivo(rs.getBoolean("activo"));

                lista.add(c);
            }
        }
        return lista;
    }

    public void guardarTodos(Cliente[] clientes) throws SQLException {
        if (clientes == null) {
            return;
        }

        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(SQL_UPSERT)) {

            conn.setAutoCommit(false);
            try {
                for (Cliente c : clientes) {
                    Date fecha = c.getFechaRegistro() != null ? c.getFechaRegistro() : new Date();
                    ps.setString(1, c.getDocumento());
                    ps.setString(2, c.getTipoDocumento().name());
                    ps.setString(3, c.getNombres());
                    ps.setString(4, c.getTelefono());
                    ps.setString(5, c.getCorreo());
                    ps.setString(6, c.getDireccion());
                    ps.setTimestamp(7, new Timestamp(fecha.getTime()));
                    ps.setBoolean(8, c.isActivo());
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