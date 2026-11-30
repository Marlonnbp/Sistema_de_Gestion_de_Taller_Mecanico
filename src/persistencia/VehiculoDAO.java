package persistencia;

import gestores.GestorClientes;
import gestores.GestorModelos;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import modelo.Cliente;
import modelo.Modelo;
import modelo.TipoCombustible;
import modelo.Transmision;
import modelo.Vehiculo;

public class VehiculoDAO {

    private static final String SQL_SELECT_TODOS =
            "SELECT placa, codigo_modelo, anio, color, kilometraje, vin, "
            + "combustible, transmision, documento_propietario, activo FROM vehiculos";

    private static final String SQL_UPSERT =
            "INSERT INTO vehiculos ("
            + "placa, codigo_modelo, anio, color, kilometraje, vin, "
            + "combustible, transmision, documento_propietario, activo"
            + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?) "
            + "ON DUPLICATE KEY UPDATE "
            + "codigo_modelo = VALUES(codigo_modelo), "
            + "anio = VALUES(anio), "
            + "color = VALUES(color), "
            + "kilometraje = VALUES(kilometraje), "
            + "vin = VALUES(vin), "
            + "combustible = VALUES(combustible), "
            + "transmision = VALUES(transmision), "
            + "documento_propietario = VALUES(documento_propietario), "
            + "activo = VALUES(activo)";

    public List<Vehiculo> listarTodos(GestorModelos gestorModelos, GestorClientes gestorClientes)
            throws SQLException {
        List<Vehiculo> lista = new ArrayList<>();

        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(SQL_SELECT_TODOS);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                String placa = rs.getString("placa");
                String codigoModelo = rs.getString("codigo_modelo");
                Modelo modelo = gestorModelos.leerCualquiera(codigoModelo);
                if (modelo == null) {
                    throw new SQLException("Referencia inexistente en vehiculos: modelo " + codigoModelo);
                }

                String docPropietario = rs.getString("documento_propietario");
                Cliente propietario = gestorClientes.leerCualquiera(docPropietario);
                if (propietario == null) {
                    throw new SQLException("Referencia inexistente en vehiculos: cliente " + docPropietario);
                }

                int anio = rs.getInt("anio");
                String color = rs.getString("color");
                int km = rs.getInt("kilometraje");
                String vinDb = rs.getString("vin");
                String vin = vinDb == null ? "" : vinDb;
                TipoCombustible combustible = TipoCombustible.valueOf(rs.getString("combustible"));
                Transmision transmision = Transmision.valueOf(rs.getString("transmision"));

                Vehiculo v = new Vehiculo(placa, modelo, anio, color == null ? "" : color,
                        km, vin, combustible, transmision, propietario);
                v.setActivo(rs.getBoolean("activo"));
                lista.add(v);
            }
        }
        return lista;
    }

    public void guardarTodos(Vehiculo[] vehiculos) throws SQLException {
        if (vehiculos == null) {
            return;
        }

        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(SQL_UPSERT)) {

            conn.setAutoCommit(false);
            try {
                for (Vehiculo v : vehiculos) {
                    ps.setString(1, v.getPlaca());
                    ps.setString(2, v.getModelo().getCodigo());
                    ps.setInt(3, v.getAnio());
                    ps.setString(4, v.getColor());
                    ps.setInt(5, v.getKilometraje());

                    String vin = v.getVin();
                    if (vin == null || vin.isBlank()) {
                        ps.setNull(6, Types.VARCHAR);
                    } else {
                        ps.setString(6, vin);
                    }

                    ps.setString(7, v.getCombustible().name());
                    ps.setString(8, v.getTransmision().name());
                    ps.setString(9, v.getPropietario().getDocumento());
                    ps.setBoolean(10, v.isActivo());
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