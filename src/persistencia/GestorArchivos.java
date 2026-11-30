package persistencia;

import gestores.Taller;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import modelo.Cliente;
import modelo.Compra;
import modelo.Factura;
import modelo.ItemCatalogo;
import modelo.Marca;
import modelo.Modelo;
import modelo.OrdenTrabajo;
import modelo.Proveedor;
import modelo.Usuario;
import modelo.Vehiculo;

/**
 * Persistencia respaldada en MySQL (taller_mecanico) a través de sus DAOs.
 */
public class GestorArchivos {

    private final Path carpeta;
    private final UsuarioDAO usuarioDAO = new UsuarioDAO();
    private final MarcaDAO marcaDAO = new MarcaDAO();
    private final ModeloDAO modeloDAO = new ModeloDAO();
    private final ClienteDAO clienteDAO = new ClienteDAO();
    private final ProveedorDAO proveedorDAO = new ProveedorDAO();
    private final VehiculoDAO vehiculoDAO = new VehiculoDAO();
    private final ItemCatalogoDAO itemCatalogoDAO = new ItemCatalogoDAO();
    private final OrdenTrabajoDAO ordenTrabajoDAO = new OrdenTrabajoDAO();
    private final FacturaDAO facturaDAO = new FacturaDAO();
    private final CompraDAO compraDAO = new CompraDAO();

    public GestorArchivos(Path carpeta) {
        this.carpeta = carpeta;
    }

    // ================================================================ CARGA

    /**
     * Carga los datos desde MySQL respetando el orden de dependencias.
     */
    public void cargar(Taller t) throws IOException {
        Files.createDirectories(carpeta);

        try {
            for (Usuario u : usuarioDAO.listarTodos()) {
                t.getUsuarios().agregar(u);
            }
            for (Cliente c : clienteDAO.listarTodos()) {
                t.getClientes().agregar(c);
            }
            for (Proveedor prov : proveedorDAO.listarTodos()) {
                t.getProveedores().agregar(prov);
            }
            for (Marca m : marcaDAO.listarTodos()) {
                t.getMarcas().agregar(m);
            }
            for (Modelo mod : modeloDAO.listarTodos(t.getMarcas())) {
                t.getModelos().agregar(mod);
            }
            for (Vehiculo v : vehiculoDAO.listarTodos(t.getModelos(), t.getClientes())) {
                t.getVehiculos().agregar(v);
            }
            for (ItemCatalogo item : itemCatalogoDAO.listarTodos(t.getProveedores(), t.getModelos())) {
                t.getCatalogo().agregar(item);
            }
            for (OrdenTrabajo o : ordenTrabajoDAO.listarTodos(
                    t.getClientes(), t.getVehiculos(), t.getUsuarios(), t.getCatalogo())) {
                t.getOrdenes().agregar(o);
            }
            for (Factura f : facturaDAO.listarTodos(t.getOrdenes())) {
                t.getFacturas().agregar(f);
            }
            for (Compra c : compraDAO.listarTodos(t.getProveedores(), t.getCatalogo())) {
                t.getCompras().agregar(c);
            }
        } catch (SQLException ex) {
            throw new IOException("Error cargando datos desde MySQL: " + ex.getMessage(), ex);
        }

        t.getUsuarios().asegurarAdministrador();
    }

    // ================================================================ GUARDADO

    /**
     * Guarda todas las entidades y registros en MySQL.
     */
    public synchronized void guardar(Taller t) throws IOException {
        Files.createDirectories(carpeta);

        try {
            usuarioDAO.guardarTodos(t.getUsuarios().listarTodos());
            clienteDAO.guardarTodos(t.getClientes().listarTodos());
            proveedorDAO.guardarTodos(t.getProveedores().listarTodos());
            marcaDAO.guardarTodos(t.getMarcas().listarTodos());
            modeloDAO.guardarTodos(t.getModelos().listarTodos());
            vehiculoDAO.guardarTodos(t.getVehiculos().listarTodos());
            itemCatalogoDAO.guardarTodos(t.getCatalogo().listarTodos());
            ordenTrabajoDAO.guardarTodos(t.getOrdenes().listarTodos());
            facturaDAO.guardarTodos(t.getFacturas().listarTodos());
            compraDAO.guardarTodos(t.getCompras().listarTodos());
        } catch (SQLException ex) {
            throw new IOException("Error guardando datos en MySQL: " + ex.getMessage(), ex);
        }
    }
}