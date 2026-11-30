package persistencia;

import gestores.GestorOrdenes;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import modelo.Factura;
import modelo.MetodoPago;
import modelo.OrdenTrabajo;

public class FacturaDAO {

    private static final String SQL_SELECT =
            "SELECT numero, fecha_emision, subtotal, igv, total, codigo_orden, "
            + "metodo_pago, documento_cliente, nombre_cliente, descripcion_vehiculo "
            + "FROM facturas";

    private static final String SQL_UPSERT =
            "INSERT INTO facturas ("
            + "numero, fecha_emision, subtotal, igv, total, codigo_orden, "
            + "metodo_pago, documento_cliente, nombre_cliente, descripcion_vehiculo"
            + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?) "
            + "ON DUPLICATE KEY UPDATE "
            + "fecha_emision = VALUES(fecha_emision), "
            + "subtotal = VALUES(subtotal), "
            + "igv = VALUES(igv), "
            + "total = VALUES(total), "
            + "codigo_orden = VALUES(codigo_orden), "
            + "metodo_pago = VALUES(metodo_pago), "
            + "documento_cliente = VALUES(documento_cliente), "
            + "nombre_cliente = VALUES(nombre_cliente), "
            + "descripcion_vehiculo = VALUES(descripcion_vehiculo)";

    public List<Factura> listarTodos(GestorOrdenes gestorOrdenes) throws SQLException {
        List<Factura> facturas = new ArrayList<>();

        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(SQL_SELECT);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                String numero = rs.getString("numero");
                Timestamp ts = rs.getTimestamp("fecha_emision");
                Date fechaEmision = ts != null ? new Date(ts.getTime()) : new Date();

                double subtotal = rs.getDouble("subtotal");
                double igv = rs.getDouble("igv");
                double total = rs.getDouble("total");

                String codigoOrden = rs.getString("codigo_orden");
                OrdenTrabajo orden = gestorOrdenes.leerCualquiera(codigoOrden);
                if (orden == null) {
                    throw new SQLException("Referencia inexistente en facturas: orden " + codigoOrden);
                }

                String metodoStr = rs.getString("metodo_pago");
                MetodoPago metodoPago = (metodoStr == null || metodoStr.isBlank())
                        ? MetodoPago.NO_REGISTRADO
                        : MetodoPago.valueOf(metodoStr);

                String docCliente = rs.getString("documento_cliente");
                String nombreCliente = rs.getString("nombre_cliente");
                String descVehiculo = rs.getString("descripcion_vehiculo");

                facturas.add(new Factura(numero, fechaEmision, subtotal, igv, total,
                        orden, metodoPago, docCliente, nombreCliente, descVehiculo));
            }
        }

        return facturas;
    }

    public void guardarTodos(Factura[] facturas) throws SQLException {
        if (facturas == null) {
            return;
        }

        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(SQL_UPSERT)) {

            conn.setAutoCommit(false);
            try {
                for (Factura f : facturas) {
                    ps.setString(1, f.getNumero());
                    Date fecha = f.getFechaEmision() != null ? f.getFechaEmision() : new Date();
                    ps.setTimestamp(2, new Timestamp(fecha.getTime()));
                    ps.setDouble(3, f.getSubtotal());
                    ps.setDouble(4, f.getIgv());
                    ps.setDouble(5, f.getTotal());
                    ps.setString(6, f.getOrden().getCodigo());
                    ps.setString(7, f.getMetodoPago().name());
                    ps.setString(8, f.getDocumentoCliente());
                    ps.setString(9, f.getNombreCliente());
                    ps.setString(10, f.getDescripcionVehiculo());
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