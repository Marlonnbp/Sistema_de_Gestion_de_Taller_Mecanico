package persistencia;

import gestores.Catalogo;
import gestores.GestorProveedores;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import modelo.Compra;
import modelo.ItemCatalogo;
import modelo.Proveedor;
import modelo.Repuesto;

public class CompraDAO {

    private static final String SQL_SELECT =
            "SELECT numero, fecha, ruc_proveedor, codigo_item, cantidad, "
            + "costo_unitario, documento_referencia, login_usuario "
            + "FROM compras";

    private static final String SQL_UPSERT =
            "INSERT INTO compras ("
            + "numero, fecha, ruc_proveedor, codigo_item, cantidad, "
            + "costo_unitario, documento_referencia, login_usuario"
            + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?) "
            + "ON DUPLICATE KEY UPDATE "
            + "fecha = VALUES(fecha), "
            + "ruc_proveedor = VALUES(ruc_proveedor), "
            + "codigo_item = VALUES(codigo_item), "
            + "cantidad = VALUES(cantidad), "
            + "costo_unitario = VALUES(costo_unitario), "
            + "documento_referencia = VALUES(documento_referencia), "
            + "login_usuario = VALUES(login_usuario)";

    public List<Compra> listarTodos(GestorProveedores gestorProveedores, Catalogo catalogo) throws SQLException {
        List<Compra> compras = new ArrayList<>();

        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(SQL_SELECT);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                String numero = rs.getString("numero");
                Timestamp ts = rs.getTimestamp("fecha");
                Date fecha = ts != null ? new Date(ts.getTime()) : new Date();

                String ruc = rs.getString("ruc_proveedor");
                Proveedor proveedor = gestorProveedores.leerCualquiera(ruc);
                if (proveedor == null) {
                    throw new SQLException("Referencia inexistente en compras: proveedor " + ruc);
                }

                String codigoItem = rs.getString("codigo_item");
                ItemCatalogo item = catalogo.leerCualquiera(codigoItem);
                if (!(item instanceof Repuesto repuesto)) {
                    throw new SQLException("Referencia inexistente o no es repuesto en compras: " + codigoItem);
                }

                int cantidad = rs.getInt("cantidad");
                double costoUnitario = rs.getDouble("costo_unitario");
                String docRefDb = rs.getString("documento_referencia");
                String docRef = docRefDb == null ? "" : docRefDb;
                String usuarioDb = rs.getString("login_usuario");
                String usuario = usuarioDb == null ? "" : usuarioDb;

                compras.add(new Compra(numero, fecha, proveedor, repuesto,
                        cantidad, costoUnitario, docRef, usuario));
            }
        }

        return compras;
    }

    public void guardarTodos(Compra[] compras) throws SQLException {
        if (compras == null) {
            return;
        }

        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(SQL_UPSERT)) {

            conn.setAutoCommit(false);
            try {
                for (Compra c : compras) {
                    ps.setString(1, c.getNumero());
                    Date fecha = c.getFecha() != null ? c.getFecha() : new Date();
                    ps.setTimestamp(2, new Timestamp(fecha.getTime()));
                    ps.setString(3, c.getProveedor().getRuc());
                    ps.setString(4, c.getRepuesto().getCodigo());
                    ps.setInt(5, c.getCantidad());
                    ps.setDouble(6, c.getCostoUnitario());

                    String docRef = c.getDocumentoReferencia();
                    if (docRef == null || docRef.isBlank()) {
                        ps.setNull(7, Types.VARCHAR);
                    } else {
                        ps.setString(7, docRef);
                    }

                    String usuario = c.getUsuario();
                    if (usuario == null || usuario.isBlank()) {
                        ps.setNull(8, Types.VARCHAR);
                    } else {
                        ps.setString(8, usuario);
                    }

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