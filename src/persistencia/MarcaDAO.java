package persistencia;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import modelo.Marca;

public class MarcaDAO {

    private static final String SQL_SELECT_TODOS =
            "SELECT codigo, nombre, activo FROM marcas";

    private static final String SQL_UPSERT =
            "INSERT INTO marcas (codigo, nombre, activo) "
            + "VALUES (?, ?, ?) "
            + "ON DUPLICATE KEY UPDATE "
            + "nombre = VALUES(nombre), "
            + "activo = VALUES(activo)";

    public List<Marca> listarTodos() throws SQLException {
        List<Marca> lista = new ArrayList<>();

        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(SQL_SELECT_TODOS);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Marca m = new Marca(rs.getString("codigo"), rs.getString("nombre"));
                m.setActivo(rs.getBoolean("activo"));
                lista.add(m);
            }
        }
        return lista;
    }

    public void guardarTodos(Marca[] marcas) throws SQLException {
        if (marcas == null) {
            return;
        }

        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(SQL_UPSERT)) {

            conn.setAutoCommit(false);
            try {
                for (Marca m : marcas) {
                    ps.setString(1, m.getCodigo());
                    ps.setString(2, m.getNombre());
                    ps.setBoolean(3, m.isActivo());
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