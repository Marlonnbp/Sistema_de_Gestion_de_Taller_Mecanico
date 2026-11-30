package persistencia;

import gestores.GestorMarcas;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import modelo.Marca;
import modelo.Modelo;
import modelo.TipoVehiculo;

public class ModeloDAO {

    private static final String SQL_SELECT_TODOS =
            "SELECT codigo, codigo_marca, nombre, tipo, activo FROM modelos";

    private static final String SQL_UPSERT =
            "INSERT INTO modelos (codigo, codigo_marca, nombre, tipo, activo) "
            + "VALUES (?, ?, ?, ?, ?) "
            + "ON DUPLICATE KEY UPDATE "
            + "codigo_marca = VALUES(codigo_marca), "
            + "nombre = VALUES(nombre), "
            + "tipo = VALUES(tipo), "
            + "activo = VALUES(activo)";

    public List<Modelo> listarTodos(GestorMarcas gestorMarcas) throws SQLException {
        List<Modelo> lista = new ArrayList<>();

        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(SQL_SELECT_TODOS);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                String codigo = rs.getString("codigo");
                String codigoMarca = rs.getString("codigo_marca");
                Marca marca = gestorMarcas.leerCualquiera(codigoMarca);
                if (marca == null) {
                    throw new SQLException("Referencia inexistente en modelos: marca " + codigoMarca);
                }

                String nombre = rs.getString("nombre");
                TipoVehiculo tipo = TipoVehiculo.valueOf(rs.getString("tipo"));

                Modelo modelo = new Modelo(codigo, marca, nombre, tipo);
                modelo.setActivo(rs.getBoolean("activo"));
                lista.add(modelo);
            }
        }
        return lista;
    }

    public void guardarTodos(Modelo[] modelos) throws SQLException {
        if (modelos == null) {
            return;
        }

        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(SQL_UPSERT)) {

            conn.setAutoCommit(false);
            try {
                for (Modelo m : modelos) {
                    ps.setString(1, m.getCodigo());
                    ps.setString(2, m.getMarca().getCodigo());
                    ps.setString(3, m.getNombre());
                    ps.setString(4, m.getTipo().name());
                    ps.setBoolean(5, m.isActivo());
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