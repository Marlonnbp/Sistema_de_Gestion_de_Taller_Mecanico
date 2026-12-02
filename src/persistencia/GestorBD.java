package persistencia;

import gestores.Taller;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Date;
import modelo.*;

/**
 * Persistencia en SQLite (archivo datos/taller.db). El esquema tiene claves primarias y foráneas,
 * por lo que la propia base garantiza la integridad referencial. Cada guardado es una única
 * transacción: si algo falla se revierte y la base queda como estaba.
 * Requiere el driver lib/sqlite-jdbc-*.jar en el classpath.
 */
public class GestorBD implements Persistencia, AutoCloseable {

    private static final String ESQUEMA = """
        CREATE TABLE IF NOT EXISTS usuarios (
            login TEXT PRIMARY KEY, nombre TEXT NOT NULL, rol TEXT NOT NULL, sal TEXT NOT NULL, hash_clave TEXT NOT NULL,
            activo INTEGER NOT NULL, debe_cambiar_clave INTEGER NOT NULL,
            intentos_fallidos INTEGER NOT NULL, bloqueado_hasta INTEGER NOT NULL);
        CREATE TABLE IF NOT EXISTS clientes (
            documento TEXT PRIMARY KEY, tipo_documento TEXT NOT NULL, nombres TEXT NOT NULL, telefono TEXT,
            correo TEXT, direccion TEXT, activo INTEGER NOT NULL, fecha_registro INTEGER NOT NULL);
        CREATE TABLE IF NOT EXISTS proveedores (
            ruc TEXT PRIMARY KEY, razon_social TEXT NOT NULL, contacto TEXT, telefono TEXT, correo TEXT,
            direccion TEXT, activo INTEGER NOT NULL);
        CREATE TABLE IF NOT EXISTS marcas (
            codigo TEXT PRIMARY KEY, nombre TEXT NOT NULL, activo INTEGER NOT NULL);
        CREATE TABLE IF NOT EXISTS modelos (
            codigo TEXT PRIMARY KEY, marca TEXT NOT NULL REFERENCES marcas(codigo), nombre TEXT NOT NULL,
            tipo TEXT NOT NULL, activo INTEGER NOT NULL);
        CREATE TABLE IF NOT EXISTS catalogo (
            codigo TEXT PRIMARY KEY, tipo TEXT NOT NULL CHECK (tipo IN ('SERVICIO','REPUESTO')),
            nombre TEXT NOT NULL, precio REAL NOT NULL CHECK (precio >= 0), activo INTEGER NOT NULL,
            stock INTEGER, stock_minimo INTEGER, costo REAL,
            proveedor TEXT REFERENCES proveedores(ruc), modelo_compatible TEXT REFERENCES modelos(codigo));
        CREATE TABLE IF NOT EXISTS vehiculos (
            placa TEXT PRIMARY KEY, anio INTEGER NOT NULL, color TEXT, kilometraje INTEGER NOT NULL,
            propietario TEXT NOT NULL REFERENCES clientes(documento), activo INTEGER NOT NULL,
            modelo TEXT NOT NULL REFERENCES modelos(codigo), vin TEXT, combustible TEXT NOT NULL,
            transmision TEXT NOT NULL);
        CREATE TABLE IF NOT EXISTS ordenes (
            codigo TEXT PRIMARY KEY, fecha_ingreso INTEGER NOT NULL, motivo TEXT NOT NULL, estado TEXT NOT NULL,
            cliente TEXT NOT NULL REFERENCES clientes(documento), vehiculo TEXT NOT NULL REFERENCES vehiculos(placa),
            mecanico TEXT REFERENCES usuarios(login), km_ingreso INTEGER, nivel_combustible TEXT,
            observaciones TEXT, entrega_estimada TEXT, diagnostico TEXT, fecha_diagnostico INTEGER);
        CREATE TABLE IF NOT EXISTS orden_items (
            orden TEXT NOT NULL REFERENCES ordenes(codigo), posicion INTEGER NOT NULL,
            item TEXT NOT NULL REFERENCES catalogo(codigo), cantidad INTEGER NOT NULL,
            precio_unitario REAL NOT NULL, descripcion TEXT, PRIMARY KEY (orden, posicion));
        CREATE TABLE IF NOT EXISTS facturas (
            numero TEXT PRIMARY KEY, fecha_emision INTEGER NOT NULL, subtotal REAL NOT NULL, igv REAL NOT NULL,
            total REAL NOT NULL, orden TEXT NOT NULL REFERENCES ordenes(codigo), metodo_pago TEXT NOT NULL,
            documento_cliente TEXT, nombre_cliente TEXT, descripcion_vehiculo TEXT);
        CREATE TABLE IF NOT EXISTS compras (
            numero TEXT PRIMARY KEY, fecha INTEGER NOT NULL, proveedor TEXT NOT NULL REFERENCES proveedores(ruc),
            repuesto TEXT NOT NULL REFERENCES catalogo(codigo), cantidad INTEGER NOT NULL,
            costo_unitario REAL NOT NULL, documento_referencia TEXT, usuario TEXT);
        CREATE TABLE IF NOT EXISTS repuesto_alternativos (
            repuesto_a TEXT NOT NULL REFERENCES catalogo(codigo), repuesto_b TEXT NOT NULL REFERENCES catalogo(codigo),
            PRIMARY KEY (repuesto_a, repuesto_b), CHECK (repuesto_a < repuesto_b));
        CREATE TABLE IF NOT EXISTS auditoria (
            codigo TEXT PRIMARY KEY, fecha INTEGER NOT NULL, usuario TEXT, modulo TEXT, detalle TEXT);
        CREATE INDEX IF NOT EXISTS idx_auditoria_fecha ON auditoria(fecha);
        CREATE INDEX IF NOT EXISTS idx_vehiculos_propietario ON vehiculos(propietario);
        CREATE INDEX IF NOT EXISTS idx_ordenes_estado ON ordenes(estado);
        CREATE INDEX IF NOT EXISTS idx_ordenes_vehiculo ON ordenes(vehiculo);
        CREATE INDEX IF NOT EXISTS idx_facturas_fecha ON facturas(fecha_emision);
        """;

    /** Tablas en orden de dependencia (las referenciadas primero). */
    private static final String[] TABLAS = {
        "usuarios", "clientes", "proveedores", "marcas", "modelos", "catalogo", "repuesto_alternativos", "vehiculos",
        "ordenes", "orden_items", "facturas", "compras", "auditoria"
    };

    @FunctionalInterface
    private interface Fila {
        void leer(ResultSet rs) throws SQLException;
    }

    private final Path archivo;
    private Connection conexion;

    public GestorBD(Path archivo) {
        this.archivo = archivo;
    }

    /** Indica si la base ya tiene datos (para decidir si hay que migrar desde los .txt). */
    public boolean estaVacia() throws IOException {
        abrir();
        try (Statement st = conexion.createStatement();
                ResultSet rs = st.executeQuery("SELECT (SELECT COUNT(*) FROM usuarios) + (SELECT COUNT(*) FROM clientes)")) {
            return rs.next() && rs.getInt(1) == 0;
        } catch (SQLException ex) {
            throw new IOException("No se pudo consultar la base de datos: " + ex.getMessage(), ex);
        }
    }

    private synchronized void abrir() throws IOException {
        if (conexion != null) {
            return;
        }
        try {
            if (archivo.getParent() != null) {
                Files.createDirectories(archivo.getParent());
            }
            conexion = DriverManager.getConnection("jdbc:sqlite:" + archivo.toAbsolutePath());
            try (Statement st = conexion.createStatement()) {
                st.execute("PRAGMA foreign_keys = ON");
                st.execute("PRAGMA journal_mode = WAL");
                for (String sentencia : ESQUEMA.split(";")) {
                    if (!sentencia.isBlank()) {
                        st.execute(sentencia);
                    }
                }
            }
        } catch (SQLException ex) {
            throw new IOException("No se pudo abrir la base de datos " + archivo + ": " + ex.getMessage()
                    + " (¿está lib/sqlite-jdbc en el classpath?)", ex);
        }
    }

    /** Copia la base antes de trabajar: taller_original.db (una vez) y taller_ultimo.db (cada inicio). */
    private void respaldar() throws IOException {
        if (!Files.exists(archivo)) {
            return;
        }
        Path carpeta = archivo.toAbsolutePath().getParent().resolve("respaldo_bd");
        Files.createDirectories(carpeta);
        Path original = carpeta.resolve("taller_original.db");
        if (!Files.exists(original)) {
            Files.copy(archivo, original);
        }
        Files.copy(archivo, carpeta.resolve("taller_ultimo.db"), StandardCopyOption.REPLACE_EXISTING);
    }

    @Override
    public synchronized void close() throws IOException {
        try {
            if (conexion != null) {
                conexion.close();
                conexion = null;
            }
        } catch (SQLException ex) {
            throw new IOException(ex.getMessage(), ex);
        }
    }

    // ================================================================ CARGA

    @Override
    public synchronized void cargar(Taller t) throws IOException {
        respaldar();
        abrir();
        try {
            consulta("SELECT * FROM usuarios", rs -> {
                Usuario u = new Usuario(rs.getString("login"), rs.getString("nombre"),
                        RolUsuario.valueOf(rs.getString("rol")), rs.getString("sal"), rs.getString("hash_clave"));
                u.setActivo(rs.getBoolean("activo"));
                u.setDebeCambiarClave(rs.getBoolean("debe_cambiar_clave"));
                u.setIntentosFallidos(rs.getInt("intentos_fallidos"));
                u.setBloqueadoHasta(rs.getLong("bloqueado_hasta"));
                t.getUsuarios().agregar(u);
            });

            consulta("SELECT * FROM clientes", rs -> {
                Cliente c = new Cliente(TipoDocumento.valueOf(rs.getString("tipo_documento")), rs.getString("documento"),
                        rs.getString("nombres"), texto(rs, "telefono"), texto(rs, "correo"), texto(rs, "direccion"));
                c.setActivo(rs.getBoolean("activo"));
                c.setFechaRegistro(new Date(rs.getLong("fecha_registro")));
                t.getClientes().agregar(c);
            });

            consulta("SELECT * FROM proveedores", rs -> {
                Proveedor p = new Proveedor(rs.getString("ruc"), rs.getString("razon_social"), texto(rs, "contacto"),
                        texto(rs, "telefono"), texto(rs, "correo"), texto(rs, "direccion"));
                p.setActivo(rs.getBoolean("activo"));
                t.getProveedores().agregar(p);
            });

            consulta("SELECT * FROM marcas", rs -> {
                Marca m = new Marca(rs.getString("codigo"), rs.getString("nombre"));
                m.setActivo(rs.getBoolean("activo"));
                t.getMarcas().agregar(m);
            });

            consulta("SELECT * FROM modelos", rs -> {
                Modelo m = new Modelo(rs.getString("codigo"), t.getMarcas().leerCualquiera(rs.getString("marca")),
                        rs.getString("nombre"), TipoVehiculo.valueOf(rs.getString("tipo")));
                m.setActivo(rs.getBoolean("activo"));
                t.getModelos().agregar(m);
            });

            t.modeloPorDefecto();

            consulta("SELECT * FROM catalogo", rs -> {
                ItemCatalogo item;
                if (rs.getString("tipo").equals("SERVICIO")) {
                    item = new Servicio(rs.getString("codigo"), rs.getString("nombre"), rs.getDouble("precio"));
                } else {
                    Repuesto r = new Repuesto(rs.getString("codigo"), rs.getString("nombre"), rs.getDouble("precio"),
                            rs.getInt("stock"));
                    r.setStockMinimo(rs.getInt("stock_minimo"));
                    r.setCosto(rs.getDouble("costo"));
                    String prov = rs.getString("proveedor");
                    r.setProveedor(prov == null ? null : t.getProveedores().leerCualquiera(prov));
                    String mod = rs.getString("modelo_compatible");
                    r.setModeloCompatible(mod == null ? null : t.getModelos().leerCualquiera(mod));
                    item = r;
                }
                item.setActivo(rs.getBoolean("activo"));
                t.getCatalogo().agregar(item);
            });

            consulta("SELECT * FROM repuesto_alternativos", rs -> {
                Repuesto a = (Repuesto) t.getCatalogo().leerCualquiera(rs.getString("repuesto_a"));
                Repuesto b = (Repuesto) t.getCatalogo().leerCualquiera(rs.getString("repuesto_b"));
                a.agregarAlternativo(b);
                b.agregarAlternativo(a);
            });

            consulta("SELECT * FROM vehiculos", rs -> {
                Vehiculo v = new Vehiculo(rs.getString("placa"), t.getModelos().leerCualquiera(rs.getString("modelo")),
                        rs.getInt("anio"), texto(rs, "color"), rs.getInt("kilometraje"), texto(rs, "vin"),
                        TipoCombustible.valueOf(rs.getString("combustible")),
                        Transmision.valueOf(rs.getString("transmision")),
                        t.getClientes().leerCualquiera(rs.getString("propietario")));
                v.setActivo(rs.getBoolean("activo"));
                t.getVehiculos().agregar(v);
            });

            consulta("SELECT * FROM ordenes ORDER BY codigo", rs -> {
                OrdenTrabajo o = new OrdenTrabajo(rs.getString("codigo"), rs.getString("motivo"),
                        t.getClientes().leerCualquiera(rs.getString("cliente")),
                        t.getVehiculos().leerCualquiera(rs.getString("vehiculo")));
                o.setFechaIngreso(new Date(rs.getLong("fecha_ingreso")));
                String login = rs.getString("mecanico");
                Usuario mecanico = login == null ? null : t.getUsuarios().leerCualquiera(login);
                String nivel = rs.getString("nivel_combustible");
                o.registrarRecepcion(rs.getInt("km_ingreso"),
                        nivel == null ? NivelCombustible.NO_REGISTRADO : NivelCombustible.valueOf(nivel),
                        texto(rs, "observaciones"), texto(rs, "entrega_estimada"));
                Diagnostico d = null;
                String desc = rs.getString("diagnostico");
                if (desc != null && !desc.isEmpty()) {
                    d = new Diagnostico(desc, new Date(rs.getLong("fecha_diagnostico")));
                }
                o.restaurar(EstadoOrden.valueOf(rs.getString("estado")), mecanico, d);
                t.getOrdenes().agregar(o);
            });

            consulta("SELECT * FROM orden_items ORDER BY orden, posicion", rs -> {
                OrdenTrabajo o = t.getOrdenes().leerCualquiera(rs.getString("orden"));
                ItemCatalogo ref = t.getCatalogo().leerCualquiera(rs.getString("item"));
                o.cargarItemHistorico(new ItemCotizacion(ref, rs.getInt("cantidad"), rs.getDouble("precio_unitario"),
                        rs.getString("descripcion") == null ? ref.getNombre() : rs.getString("descripcion")));
            });

            consulta("SELECT * FROM facturas", rs -> t.getFacturas().agregar(new Factura(rs.getString("numero"),
                    new Date(rs.getLong("fecha_emision")), rs.getDouble("subtotal"), rs.getDouble("igv"),
                    rs.getDouble("total"), t.getOrdenes().leerCualquiera(rs.getString("orden")),
                    MetodoPago.valueOf(rs.getString("metodo_pago")), texto(rs, "documento_cliente"),
                    texto(rs, "nombre_cliente"), texto(rs, "descripcion_vehiculo"))));

            consulta("SELECT * FROM compras", rs -> t.getCompras().agregar(new Compra(rs.getString("numero"),
                    new Date(rs.getLong("fecha")), t.getProveedores().leerCualquiera(rs.getString("proveedor")),
                    (Repuesto) t.getCatalogo().leerCualquiera(rs.getString("repuesto")), rs.getInt("cantidad"),
                    rs.getDouble("costo_unitario"), texto(rs, "documento_referencia"), texto(rs, "usuario"))));

            consulta("SELECT * FROM auditoria ORDER BY codigo", rs -> t.getAuditoria().agregar(
                    new RegistroAuditoria(rs.getString("codigo"), new Date(rs.getLong("fecha")), texto(rs, "usuario"),
                            texto(rs, "modulo"), texto(rs, "detalle"))));

            t.getUsuarios().asegurarAdministrador();
        } catch (SQLException | RuntimeException ex) {
            throw new IOException("Datos inválidos en la base de datos: " + ex.getMessage(), ex);
        }
    }

    // ================================================================ GUARDADO

    /** Reescribe todas las tablas en una sola transacción (atómica): o se guarda todo o nada. */
    @Override
    public synchronized void guardar(Taller t) throws IOException {
        abrir();
        try {
            conexion.setAutoCommit(false);
            try {
                try (Statement st = conexion.createStatement()) {
                    for (int i = TABLAS.length - 1; i >= 0; i--) {
                        st.executeUpdate("DELETE FROM " + TABLAS[i]);
                    }
                }
                escribirTodo(t);
                conexion.commit();
            } catch (SQLException | RuntimeException ex) {
                conexion.rollback();
                throw ex;
            } finally {
                conexion.setAutoCommit(true);
            }
        } catch (SQLException | RuntimeException ex) {
            throw new IOException("No se pudo guardar en la base de datos: " + ex.getMessage(), ex);
        }
    }

    private void escribirTodo(Taller t) throws SQLException {
        for (Usuario u : t.getUsuarios().listarTodos()) {
            insertar("INSERT INTO usuarios VALUES (?,?,?,?,?,?,?,?,?)", u.getLogin(), u.getNombreCompleto(),
                    u.getRol().name(), u.getSal(), u.getHashClave(), u.isActivo(), u.isDebeCambiarClave(),
                    u.getIntentosFallidos(), u.getBloqueadoHasta());
        }
        for (Cliente c : t.getClientes().listarTodos()) {
            insertar("INSERT INTO clientes VALUES (?,?,?,?,?,?,?,?)", c.getDocumento(), c.getTipoDocumento().name(),
                    c.getNombres(), c.getTelefono(), c.getCorreo(), c.getDireccion(), c.isActivo(),
                    c.getFechaRegistro().getTime());
        }
        for (Proveedor p : t.getProveedores().listarTodos()) {
            insertar("INSERT INTO proveedores VALUES (?,?,?,?,?,?,?)", p.getRuc(), p.getRazonSocial(), p.getContacto(),
                    p.getTelefono(), p.getCorreo(), p.getDireccion(), p.isActivo());
        }
        for (Marca m : t.getMarcas().listarTodos()) {
            insertar("INSERT INTO marcas VALUES (?,?,?)", m.getCodigo(), m.getNombre(), m.isActivo());
        }
        for (Modelo m : t.getModelos().listarTodos()) {
            insertar("INSERT INTO modelos VALUES (?,?,?,?,?)", m.getCodigo(), m.getMarca().getCodigo(), m.getNombre(),
                    m.getTipo().name(), m.isActivo());
        }
        for (ItemCatalogo i : t.getCatalogo().listarTodos()) {
            if (i instanceof Repuesto r) {
                insertar("INSERT INTO catalogo VALUES (?,?,?,?,?,?,?,?,?,?)", r.getCodigo(), "REPUESTO", r.getNombre(),
                        r.getPrecio(), r.isActivo(), r.getStock(), r.getStockMinimo(), r.getCosto(),
                        r.getProveedor() == null ? null : r.getProveedor().getRuc(),
                        r.getModeloCompatible() == null ? null : r.getModeloCompatible().getCodigo());
            } else {
                insertar("INSERT INTO catalogo VALUES (?,?,?,?,?,?,?,?,?,?)", i.getCodigo(), "SERVICIO", i.getNombre(),
                        i.getPrecio(), i.isActivo(), null, null, null, null, null);
            }
        }
        for (Repuesto[] par : t.getCatalogo().paresAlternativos()) {
            insertar("INSERT INTO repuesto_alternativos VALUES (?,?)", par[0].getCodigo(), par[1].getCodigo());
        }
        for (Vehiculo v : t.getVehiculos().listarTodos()) {
            insertar("INSERT INTO vehiculos VALUES (?,?,?,?,?,?,?,?,?,?)", v.getPlaca(), v.getAnio(), v.getColor(),
                    v.getKilometraje(), v.getPropietario().getDocumento(), v.isActivo(), v.getModelo().getCodigo(),
                    v.getVin(), v.getCombustible().name(), v.getTransmision().name());
        }
        for (OrdenTrabajo o : t.getOrdenes().listarTodos()) {
            Diagnostico d = o.getDiagnostico();
            insertar("INSERT INTO ordenes VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)", o.getCodigo(), o.getFechaIngreso().getTime(),
                    o.getMotivoIngreso(), o.getEstado().name(), o.getCliente().getDocumento(), o.getVehiculo().getPlaca(),
                    o.getMecanico() == null ? null : o.getMecanico().getLogin(), o.getKilometrajeIngreso(),
                    o.getNivelCombustible().name(), o.getObservaciones(), o.getFechaEntregaEstimada(),
                    d == null ? null : d.getDescripcion(), d == null ? 0 : d.getFechaRegistro().getTime());
            for (int i = 0; i < o.getCantidadItems(); i++) {
                ItemCotizacion it = o.getItem(i);
                insertar("INSERT INTO orden_items VALUES (?,?,?,?,?,?)", o.getCodigo(), i,
                        it.getReferencia().getCodigo(), it.getCantidad(), it.getPrecioUnitario(), it.getDescripcion());
            }
        }
        for (Factura f : t.getFacturas().listarTodos()) {
            insertar("INSERT INTO facturas VALUES (?,?,?,?,?,?,?,?,?,?)", f.getNumero(), f.getFechaEmision().getTime(),
                    f.getSubtotal(), f.getIgv(), f.getTotal(), f.getOrden().getCodigo(), f.getMetodoPago().name(),
                    f.getDocumentoCliente(), f.getNombreCliente(), f.getDescripcionVehiculo());
        }
        for (Compra c : t.getCompras().listarTodos()) {
            insertar("INSERT INTO compras VALUES (?,?,?,?,?,?,?,?)", c.getNumero(), c.getFecha().getTime(),
                    c.getProveedor().getRuc(), c.getRepuesto().getCodigo(), c.getCantidad(), c.getCostoUnitario(),
                    c.getDocumentoReferencia(), String.valueOf(c.getUsuario()));
        }
        for (RegistroAuditoria a : t.getAuditoria().listarTodos()) {
            insertar("INSERT INTO auditoria VALUES (?,?,?,?,?)", a.getCodigo(), a.getFecha().getTime(), a.getUsuario(),
                    a.getModulo(), a.getDetalle());
        }
    }

    // ================================================================ AUXILIARES

    private void insertar(String sql, Object... valores) throws SQLException {
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            for (int i = 0; i < valores.length; i++) {
                Object v = valores[i];
                if (v instanceof Boolean b) {
                    ps.setInt(i + 1, b ? 1 : 0);
                } else {
                    ps.setObject(i + 1, v);
                }
            }
            ps.executeUpdate();
        }
    }

    private void consulta(String sql, Fila fila) throws SQLException {
        try (Statement st = conexion.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                fila.leer(rs);
            }
        }
    }

    private static String texto(ResultSet rs, String columna) throws SQLException {
        String v = rs.getString(columna);
        return v == null ? "" : v;
    }
}
