package persistencia;

import gestores.GestorModelos;
import gestores.GestorProveedores;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import modelo.ItemCatalogo;
import modelo.Modelo;
import modelo.Proveedor;
import modelo.Repuesto;
import modelo.Servicio;

public class ItemCatalogoDAO {

    private static final String SQL_SELECT_TODOS =
            "SELECT codigo, tipo_item, nombre, precio, stock, stock_minimo, costo, "
            + "ruc_proveedor, codigo_modelo_compatible, activo FROM items_catalogo";

    private static final String SQL_UPSERT =
            "INSERT INTO items_catalogo ("
            + "codigo, tipo_item, nombre, precio, stock, stock_minimo, costo, "
            + "ruc_proveedor, codigo_modelo_compatible, activo"
            + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?) "
            + "ON DUPLICATE KEY UPDATE "
            + "tipo_item = VALUES(tipo_item), "
            + "nombre = VALUES(nombre), "
            + "precio = VALUES(precio), "
            + "stock = VALUES(stock), "
            + "stock_minimo = VALUES(stock_minimo), "
            + "costo = VALUES(costo), "
            + "ruc_proveedor = VALUES(ruc_proveedor), "
            + "codigo_modelo_compatible = VALUES(codigo_modelo_compatible), "
            + "activo = VALUES(activo)";

    public List<ItemCatalogo> listarTodos(GestorProveedores gestorProveedores, GestorModelos gestorModelos)
            throws SQLException {
        List<ItemCatalogo> lista = new ArrayList<>();

        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(SQL_SELECT_TODOS);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                String codigo = rs.getString("codigo");
                String tipoItem = rs.getString("tipo_item");
                String nombre = rs.getString("nombre");
                double precio = rs.getDouble("precio");
                boolean activo = rs.getBoolean("activo");

                ItemCatalogo item;
                if ("SERVICIO".equalsIgnoreCase(tipoItem)) {
                    item = new Servicio(codigo, nombre, precio);
                } else if ("REPUESTO".equalsIgnoreCase(tipoItem)) {
                    int stock = rs.getInt("stock");
                    int stockMinimo = rs.getInt("stock_minimo");
                    double costo = rs.getDouble("costo");

                    Repuesto r = new Repuesto(codigo, nombre, precio, stock);
                    r.setStockMinimo(stockMinimo);
                    r.setCosto(costo);

                    String rucProv = rs.getString("ruc_proveedor");
                    if (rucProv != null && !rucProv.isBlank()) {
                        Proveedor prov = gestorProveedores.leerCualquiera(rucProv);
                        if (prov == null) {
                            throw new SQLException("Referencia inexistente en items_catalogo: proveedor " + rucProv);
                        }
                        r.setProveedor(prov);
                    }

                    String codModelo = rs.getString("codigo_modelo_compatible");
                    if (codModelo != null && !codModelo.isBlank()) {
                        Modelo mod = gestorModelos.leerCualquiera(codModelo);
                        if (mod == null) {
                            throw new SQLException("Referencia inexistente en items_catalogo: modelo " + codModelo);
                        }
                        r.setModeloCompatible(mod);
                    }

                    item = r;
                } else {
                    throw new SQLException("Tipo de ítem desconocido en BD: " + tipoItem);
                }

                item.setActivo(activo);
                lista.add(item);
            }
        }
        return lista;
    }

    public void guardarTodos(ItemCatalogo[] items) throws SQLException {
        if (items == null) {
            return;
        }

        try (Connection conn = ConexionBD.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(SQL_UPSERT)) {

            conn.setAutoCommit(false);
            try {
                for (ItemCatalogo item : items) {
                    ps.setString(1, item.getCodigo());
                    ps.setString(2, item.getTipo());
                    ps.setString(3, item.getNombre());
                    ps.setDouble(4, item.getPrecio());

                    if (item instanceof Repuesto r) {
                        ps.setInt(5, r.getStock());
                        ps.setInt(6, r.getStockMinimo());
                        ps.setDouble(7, r.getCosto());

                        if (r.getProveedor() != null) {
                            ps.setString(8, r.getProveedor().getRuc());
                        } else {
                            ps.setNull(8, Types.VARCHAR);
                        }

                        if (r.getModeloCompatible() != null) {
                            ps.setString(9, r.getModeloCompatible().getCodigo());
                        } else {
                            ps.setNull(9, Types.VARCHAR);
                        }
                    } else {
                        ps.setInt(5, 0);
                        ps.setInt(6, 0);
                        ps.setDouble(7, 0.0);
                        ps.setNull(8, Types.VARCHAR);
                        ps.setNull(9, Types.VARCHAR);
                    }

                    ps.setBoolean(10, item.isActivo());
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