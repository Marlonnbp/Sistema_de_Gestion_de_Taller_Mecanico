package persistencia;

import gestores.Catalogo;
import gestores.GestorClientes;
import gestores.GestorUsuarios;
import gestores.GestorVehiculos;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import modelo.Cliente;
import modelo.Diagnostico;
import modelo.EstadoOrden;
import modelo.ItemCatalogo;
import modelo.ItemCotizacion;
import modelo.NivelCombustible;
import modelo.OrdenTrabajo;
import modelo.Usuario;
import modelo.Vehiculo;

public class OrdenTrabajoDAO {

    private static final String SQL_SELECT_ORDENES =
            "SELECT codigo, documento_cliente, placa_vehiculo, login_mecanico, "
            + "motivo_ingreso, fecha_ingreso, estado, kilometraje_ingreso, "
            + "nivel_combustible, observaciones, fecha_entrega_estimada, "
            + "diagnostico_descripcion, diagnostico_fecha FROM ordenes_trabajo";

    private static final String SQL_SELECT_ITEMS =
            "SELECT id, codigo_orden, codigo_item, descripcion, cantidad, precio_unitario "
            + "FROM items_cotizacion ORDER BY id ASC";

    private static final String SQL_UPSERT_ORDEN =
            "INSERT INTO ordenes_trabajo ("
            + "codigo, documento_cliente, placa_vehiculo, login_mecanico, "
            + "motivo_ingreso, fecha_ingreso, estado, kilometraje_ingreso, "
            + "nivel_combustible, observaciones, fecha_entrega_estimada, "
            + "diagnostico_descripcion, diagnostico_fecha"
            + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) "
            + "ON DUPLICATE KEY UPDATE "
            + "documento_cliente = VALUES(documento_cliente), "
            + "placa_vehiculo = VALUES(placa_vehiculo), "
            + "login_mecanico = VALUES(login_mecanico), "
            + "motivo_ingreso = VALUES(motivo_ingreso), "
            + "fecha_ingreso = VALUES(fecha_ingreso), "
            + "estado = VALUES(estado), "
            + "kilometraje_ingreso = VALUES(kilometraje_ingreso), "
            + "nivel_combustible = VALUES(nivel_combustible), "
            + "observaciones = VALUES(observaciones), "
            + "fecha_entrega_estimada = VALUES(fecha_entrega_estimada), "
            + "diagnostico_descripcion = VALUES(diagnostico_descripcion), "
            + "diagnostico_fecha = VALUES(diagnostico_fecha)";

    private static final String SQL_DELETE_ITEMS_ORDEN =
            "DELETE FROM items_cotizacion WHERE codigo_orden = ?";

    private static final String SQL_INSERT_ITEM_COTIZACION =
            "INSERT INTO items_cotizacion ("
            + "codigo_orden, codigo_item, descripcion, cantidad, precio_unitario"
            + ") VALUES (?, ?, ?, ?, ?)";

    public List<OrdenTrabajo> listarTodos(
            GestorClientes gestorClientes,
            GestorVehiculos gestorVehiculos,
            GestorUsuarios gestorUsuarios,
            Catalogo catalogo) throws SQLException {

        Map<String, List<ItemCotizacion>> itemsPorOrden = cargarItemsCotizacion(catalogo);
        List<OrdenTrabajo> ordenes = new ArrayList<>();

        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(SQL_SELECT_ORDENES);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                String codigo = rs.getString("codigo");
                String docCliente = rs.getString("documento_cliente");
                Cliente cliente = gestorClientes.leerCualquiera(docCliente);
                if (cliente == null) {
                    throw new SQLException("Referencia inexistente en ordenes_trabajo: cliente " + docCliente);
                }

                String placa = rs.getString("placa_vehiculo");
                Vehiculo vehiculo = gestorVehiculos.leerCualquiera(placa);
                if (vehiculo == null) {
                    throw new SQLException("Referencia inexistente en ordenes_trabajo: vehiculo " + placa);
                }

                String motivoIngreso = rs.getString("motivo_ingreso");
                OrdenTrabajo orden = new OrdenTrabajo(codigo, motivoIngreso, cliente, vehiculo);

                Timestamp tsIngreso = rs.getTimestamp("fecha_ingreso");
                if (tsIngreso != null) {
                    orden.setFechaIngreso(new Date(tsIngreso.getTime()));
                }

                int kmIngreso = rs.getInt("kilometraje_ingreso");
                String nivelStr = rs.getString("nivel_combustible");
                NivelCombustible nivel = (nivelStr == null || nivelStr.isBlank())
                        ? NivelCombustible.NO_REGISTRADO
                        : NivelCombustible.valueOf(nivelStr);

                String obsDb = rs.getString("observaciones");
                String observaciones = obsDb == null ? "" : obsDb;

                String fechaEstDb = rs.getString("fecha_entrega_estimada");
                String fechaEntregaEstimada = fechaEstDb == null ? "" : fechaEstDb;

                orden.registrarRecepcion(kmIngreso, nivel, observaciones, fechaEntregaEstimada);

                Usuario mecanico = null;
                String loginMecanico = rs.getString("login_mecanico");
                if (loginMecanico != null && !loginMecanico.isBlank()) {
                    mecanico = gestorUsuarios.leerCualquiera(loginMecanico);
                    if (mecanico == null) {
                        throw new SQLException("Referencia inexistente en ordenes_trabajo: mecanico " + loginMecanico);
                    }
                }

                Diagnostico diagnostico = null;
                String diagDesc = rs.getString("diagnostico_descripcion");
                Timestamp tsDiag = rs.getTimestamp("diagnostico_fecha");
                if (diagDesc != null && !diagDesc.isBlank()) {
                    Date fechaDiag = tsDiag != null ? new Date(tsDiag.getTime()) : new Date();
                    diagnostico = new Diagnostico(diagDesc, fechaDiag);
                }

                EstadoOrden estado = EstadoOrden.valueOf(rs.getString("estado"));
                orden.restaurar(estado, mecanico, diagnostico);

                List<ItemCotizacion> itemsOrden = itemsPorOrden.get(codigo);
                if (itemsOrden != null) {
                    for (ItemCotizacion ic : itemsOrden) {
                        orden.cargarItemHistorico(ic);
                    }
                }

                ordenes.add(orden);
            }
        }

        return ordenes;
    }

    private Map<String, List<ItemCotizacion>> cargarItemsCotizacion(Catalogo catalogo)
            throws SQLException {
        Map<String, List<ItemCotizacion>> mapa = new HashMap<>();

        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(SQL_SELECT_ITEMS);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                String codigoOrden = rs.getString("codigo_orden");
                String codigoItem = rs.getString("codigo_item");
                ItemCatalogo ref = catalogo.leerCualquiera(codigoItem);
                if (ref == null) {
                    throw new SQLException("Referencia inexistente en items_cotizacion: item " + codigoItem);
                }

                String descripcion = rs.getString("descripcion");
                int cantidad = rs.getInt("cantidad");
                double precioUnitario = rs.getDouble("precio_unitario");

                ItemCotizacion ic = new ItemCotizacion(ref, cantidad, precioUnitario, descripcion);
                mapa.computeIfAbsent(codigoOrden, k -> new ArrayList<>()).add(ic);
            }
        }

        return mapa;
    }

    public void guardarTodos(OrdenTrabajo[] ordenes) throws SQLException {
        if (ordenes == null) {
            return;
        }

        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement psOrden = conn.prepareStatement(SQL_UPSERT_ORDEN);
             PreparedStatement psDeleteItems = conn.prepareStatement(SQL_DELETE_ITEMS_ORDEN);
             PreparedStatement psInsertItem = conn.prepareStatement(SQL_INSERT_ITEM_COTIZACION)) {

            conn.setAutoCommit(false);
            try {
                for (OrdenTrabajo o : ordenes) {
                    psOrden.setString(1, o.getCodigo());
                    psOrden.setString(2, o.getCliente().getDocumento());
                    psOrden.setString(3, o.getVehiculo().getPlaca());

                    if (o.getMecanico() != null) {
                        psOrden.setString(4, o.getMecanico().getLogin());
                    } else {
                        psOrden.setNull(4, Types.VARCHAR);
                    }

                    psOrden.setString(5, o.getMotivoIngreso());

                    if (o.getFechaIngreso() != null) {
                        psOrden.setTimestamp(6, new Timestamp(o.getFechaIngreso().getTime()));
                    } else {
                        psOrden.setTimestamp(6, new Timestamp(System.currentTimeMillis()));
                    }

                    psOrden.setString(7, o.getEstado().name());
                    psOrden.setInt(8, o.getKilometrajeIngreso());
                    psOrden.setString(9, o.getNivelCombustible().name());

                    String obs = o.getObservaciones();
                    if (obs == null || obs.isBlank()) {
                        psOrden.setNull(10, Types.VARCHAR);
                    } else {
                        psOrden.setString(10, obs);
                    }

                    String fechaEst = o.getFechaEntregaEstimada();
                    if (fechaEst == null || fechaEst.isBlank()) {
                        psOrden.setNull(11, Types.VARCHAR);
                    } else {
                        psOrden.setString(11, fechaEst);
                    }

                    Diagnostico diag = o.getDiagnostico();
                    if (diag != null && diag.getDescripcion() != null && !diag.getDescripcion().isBlank()) {
                        psOrden.setString(12, diag.getDescripcion());
                        Date fechaDiag = diag.getFechaRegistro() != null ? diag.getFechaRegistro() : new Date();
                        psOrden.setTimestamp(13, new Timestamp(fechaDiag.getTime()));
                    } else {
                        psOrden.setNull(12, Types.LONGVARCHAR);
                        psOrden.setNull(13, Types.TIMESTAMP);
                    }

                    psOrden.addBatch();

                    psDeleteItems.setString(1, o.getCodigo());
                    psDeleteItems.executeUpdate();

                    int cantItems = o.getCantidadItems();
                    for (int i = 0; i < cantItems; i++) {
                        ItemCotizacion ic = o.getItem(i);
                        psInsertItem.setString(1, o.getCodigo());
                        psInsertItem.setString(2, ic.getReferencia().getCodigo());
                        psInsertItem.setString(3, ic.getDescripcion());
                        psInsertItem.setInt(4, ic.getCantidad());
                        psInsertItem.setDouble(5, ic.getPrecioUnitario());
                        psInsertItem.addBatch();
                    }
                    if (cantItems > 0) {
                        psInsertItem.executeBatch();
                    }
                }

                psOrden.executeBatch();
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