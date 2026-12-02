package persistencia;

import gestores.Taller;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Date;
import java.util.function.Consumer;
import java.util.function.Function;
import modelo.*;
import util.Codificador;

/**
 * Persistencia en archivos .txt separados por ';'. Las columnas nuevas se agregaron al final,
 * por lo que los archivos de la versión anterior se leen sin conversión previa.
 */
public class GestorArchivos implements Persistencia {

    private static final String[] ARCHIVOS = {
        "usuarios.txt", "clientes.txt", "proveedores.txt", "marcas.txt", "modelos.txt", "catalogo.txt",
        "vehiculos.txt", "ordenes.txt", "facturas.txt", "compras.txt", "alternativos.txt", "auditoria.txt"
    };

    private final Path carpeta;

    public GestorArchivos(Path carpeta) {
        this.carpeta = carpeta;
    }

    // ================================================================ CARGA

    /**
     * Carga todos los archivos (el orden importa). Ante cualquier línea dañada se detiene,
     * para que un guardado posterior no borre información.
     */
    @Override
    public void cargar(Taller t) throws IOException {
        Files.createDirectories(carpeta);
        respaldar();

        leer("usuarios.txt", p -> {
            exigirColumnas(p, 9);
            Usuario u = new Usuario(p[0], p[1], RolUsuario.valueOf(p[2]), p[3], p[4]);
            u.setActivo(Boolean.parseBoolean(p[5]));
            u.setDebeCambiarClave(Boolean.parseBoolean(p[6]));
            u.setIntentosFallidos(Integer.parseInt(p[7]));
            u.setBloqueadoHasta(Long.parseLong(p[8]));
            t.getUsuarios().agregar(u);
        });

        leer("clientes.txt", p -> {
            exigirColumnas(p, 5, 8);
            boolean antiguo = p.length == 5;
            Cliente c = new Cliente(antiguo ? TipoDocumento.DNI : TipoDocumento.valueOf(p[5]), p[0], p[1], p[2], p[3],
                    antiguo ? "" : p[6]);
            c.setActivo(Boolean.parseBoolean(p[4]));
            if (!antiguo) {
                c.setFechaRegistro(new Date(Long.parseLong(p[7])));
            }
            t.getClientes().agregar(c);
        });

        leer("proveedores.txt", p -> {
            exigirColumnas(p, 7);
            Proveedor prov = new Proveedor(p[0], p[1], p[2], p[3], p[4], p[5]);
            prov.setActivo(Boolean.parseBoolean(p[6]));
            t.getProveedores().agregar(prov);
        });

        leer("marcas.txt", p -> {
            exigirColumnas(p, 3);
            Marca m = new Marca(p[0], p[1]);
            m.setActivo(Boolean.parseBoolean(p[2]));
            t.getMarcas().agregar(m);
        });

        leer("modelos.txt", p -> {
            exigirColumnas(p, 5);
            Modelo m = new Modelo(p[0], exigir(t.getMarcas().leerCualquiera(p[1]), "marca " + p[1]), p[2],
                    TipoVehiculo.valueOf(p[3]));
            m.setActivo(Boolean.parseBoolean(p[4]));
            t.getModelos().agregar(m);
        });

        Modelo porDefecto = t.modeloPorDefecto();

        leer("catalogo.txt", p -> {
            ItemCatalogo item;
            if (p[0].equals("SERVICIO")) {
                exigirColumnas(p, 5);
                item = new Servicio(p[1], p[2], Double.parseDouble(p[3]));
            } else if (p[0].equals("REPUESTO")) {
                exigirColumnas(p, 6, 10);
                Repuesto r = new Repuesto(p[1], p[2], Double.parseDouble(p[3]), Integer.parseInt(p[5]));
                if (p.length == 10) {
                    r.setStockMinimo(Integer.parseInt(p[6]));
                    r.setCosto(Double.parseDouble(p[7]));
                    r.setProveedor(opcional(p[8], t.getProveedores()::leerCualquiera, "proveedor"));
                    r.setModeloCompatible(opcional(p[9], t.getModelos()::leerCualquiera, "modelo"));
                }
                item = r;
            } else {
                throw new IllegalArgumentException("Tipo de ítem desconocido: " + p[0]);
            }
            item.setActivo(Boolean.parseBoolean(p[4]));
            t.getCatalogo().agregar(item);
        });

        leer("vehiculos.txt", p -> {
            exigirColumnas(p, 6, 10);
            boolean antiguo = p.length == 6;
            Vehiculo v = new Vehiculo(p[0],
                    antiguo ? porDefecto : exigir(t.getModelos().leerCualquiera(p[6]), "modelo " + p[6]),
                    Integer.parseInt(p[1]), p[2], Integer.parseInt(p[3]),
                    antiguo ? "" : p[7],
                    antiguo ? TipoCombustible.GASOLINA : TipoCombustible.valueOf(p[8]),
                    antiguo ? Transmision.CVT : Transmision.valueOf(p[9]),
                    exigir(t.getClientes().leerCualquiera(p[4]), "cliente " + p[4]));
            v.setActivo(Boolean.parseBoolean(p[5]));
            t.getVehiculos().agregar(v);
        });

        leerCrudo("ordenes.txt", c -> cargarOrden(t, c));

        leer("facturas.txt", p -> {
            exigirColumnas(p, 6, 10);
            OrdenTrabajo o = exigir(t.getOrdenes().leerCualquiera(p[5]), "orden " + p[5]);
            boolean antiguo = p.length == 6;
            t.getFacturas().agregar(new Factura(p[0], new Date(Long.parseLong(p[1])), Double.parseDouble(p[2]),
                    Double.parseDouble(p[3]), Double.parseDouble(p[4]), o,
                    antiguo ? MetodoPago.NO_REGISTRADO : MetodoPago.valueOf(p[6]),
                    antiguo ? o.getCliente().getDocumento() : p[7],
                    antiguo ? o.getCliente().getNombres() : p[8],
                    antiguo ? o.getVehiculo().getDescripcion() : p[9]));
        });

        leer("compras.txt", p -> {
            exigirColumnas(p, 8);
            if (!(t.getCatalogo().leerCualquiera(p[3]) instanceof Repuesto r)) {
                throw new IllegalArgumentException("No existe el repuesto " + p[3]);
            }
            t.getCompras().agregar(new Compra(p[0], new Date(Long.parseLong(p[1])),
                    exigir(t.getProveedores().leerCualquiera(p[2]), "proveedor " + p[2]), r,
                    Integer.parseInt(p[4]), Double.parseDouble(p[5]), p[6], p[7]));
        });

        leer("alternativos.txt", p -> {
            exigirColumnas(p, 2);
            if (!(t.getCatalogo().leerCualquiera(p[0]) instanceof Repuesto a)
                    || !(t.getCatalogo().leerCualquiera(p[1]) instanceof Repuesto b)) {
                throw new IllegalArgumentException("repuestos inexistentes: " + p[0] + ", " + p[1]);
            }
            a.agregarAlternativo(b);
            b.agregarAlternativo(a);
        });

        leer("auditoria.txt", p -> {
            exigirColumnas(p, 5);
            t.getAuditoria().agregar(new RegistroAuditoria(p[0], new Date(Long.parseLong(p[1])), p[2], p[3], p[4]));
        });

        t.getUsuarios().asegurarAdministrador();    }

    /** Las órdenes se parten antes de decodificar porque la columna de ítems tiene su propio formato. */
    private void cargarOrden(Taller t, String[] crudo) {
        exigirColumnas(crudo, 7, 14);
        String[] p = decodificar(crudo);
        OrdenTrabajo o = new OrdenTrabajo(p[0], p[2], exigir(t.getClientes().leerCualquiera(p[4]), "cliente " + p[4]),
                exigir(t.getVehiculos().leerCualquiera(p[5]), "vehículo " + p[5]));
        o.setFechaIngreso(new Date(Long.parseLong(p[1])));

        Usuario mecanico = null;
        Diagnostico diagnostico = null;
        if (p.length == 14) {
            mecanico = opcional(p[7], t.getUsuarios()::leerCualquiera, "usuario");
            o.registrarRecepcion(Integer.parseInt(p[8]), NivelCombustible.valueOf(p[9]), p[10], p[11]);
            if (!p[12].isEmpty()) {
                diagnostico = new Diagnostico(p[12], new Date(Long.parseLong(p[13])));
            }
        }
        o.restaurar(EstadoOrden.valueOf(p[3]), mecanico, diagnostico);

        if (!crudo[6].isEmpty()) {
            for (String texto : crudo[6].split("\\|")) {
                String[] d = texto.split(",", -1);
                exigirColumnas(d, 3, 4);
                String codigo = Codificador.decodificar(d[0]);
                ItemCatalogo ref = exigir(t.getCatalogo().leerCualquiera(codigo), "ítem " + codigo);
                o.cargarItemHistorico(new ItemCotizacion(ref, Integer.parseInt(d[1]), Double.parseDouble(d[2]),
                        d.length == 4 ? Codificador.decodificar(d[3]) : ref.getNombre()));
            }
        }
        t.getOrdenes().agregar(o);
    }

    // ================================================================ GUARDADO

    /** Escribe primero archivos temporales y recién entonces reemplaza los definitivos. */
    @Override
    public synchronized void guardar(Taller t) throws IOException {
        Files.createDirectories(carpeta);

        escribir("usuarios.txt", t.getUsuarios().listarTodos(), u -> unir(u.getLogin(), u.getNombreCompleto(),
                u.getRol(), u.getSal(), u.getHashClave(), u.isActivo(), u.isDebeCambiarClave(),
                u.getIntentosFallidos(), u.getBloqueadoHasta()));

        escribir("clientes.txt", t.getClientes().listarTodos(), c -> unir(c.getDocumento(), c.getNombres(),
                c.getTelefono(), c.getCorreo(), c.isActivo(), c.getTipoDocumento(), c.getDireccion(),
                c.getFechaRegistro().getTime()));

        escribir("proveedores.txt", t.getProveedores().listarTodos(), p -> unir(p.getRuc(), p.getRazonSocial(),
                p.getContacto(), p.getTelefono(), p.getCorreo(), p.getDireccion(), p.isActivo()));

        escribir("marcas.txt", t.getMarcas().listarTodos(),
                m -> unir(m.getCodigo(), m.getNombre(), m.isActivo()));

        escribir("modelos.txt", t.getModelos().listarTodos(), m -> unir(m.getCodigo(), m.getMarca().getCodigo(),
                m.getNombre(), m.getTipo(), m.isActivo()));

        escribir("catalogo.txt", t.getCatalogo().listarTodos(), ItemCatalogo::toLinea);

        escribir("vehiculos.txt", t.getVehiculos().listarTodos(), v -> unir(v.getPlaca(), v.getAnio(), v.getColor(),
                v.getKilometraje(), v.getPropietario().getDocumento(), v.isActivo(), v.getModelo().getCodigo(),
                v.getVin(), v.getCombustible(), v.getTransmision()));

        escribir("ordenes.txt", t.getOrdenes().listarTodos(), this::lineaOrden);

        escribir("facturas.txt", t.getFacturas().listarTodos(), f -> unir(f.getNumero(),
                f.getFechaEmision().getTime(), f.getSubtotal(), f.getIgv(), f.getTotal(), f.getOrden().getCodigo(),
                f.getMetodoPago(), f.getDocumentoCliente(), f.getNombreCliente(), f.getDescripcionVehiculo()));

        escribir("compras.txt", t.getCompras().listarTodos(), c -> unir(c.getNumero(), c.getFecha().getTime(),
                c.getProveedor().getRuc(), c.getRepuesto().getCodigo(), c.getCantidad(), c.getCostoUnitario(),
                c.getDocumentoReferencia(), c.getUsuario()));

        escribir("alternativos.txt", t.getCatalogo().paresAlternativos(),
                par -> unir(par[0].getCodigo(), par[1].getCodigo()));

        escribir("auditoria.txt", t.getAuditoria().listarTodos(), a -> unir(a.getCodigo(), a.getFecha().getTime(),
                a.getUsuario(), a.getModulo(), a.getDetalle()));

        for (String nombre : ARCHIVOS) {
            Files.move(carpeta.resolve(nombre + ".tmp"), carpeta.resolve(nombre), StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private String lineaOrden(OrdenTrabajo o) {
        StringBuilder items = new StringBuilder();
        for (int i = 0; i < o.getCantidadItems(); i++) {
            ItemCotizacion it = o.getItem(i);
            if (i > 0) {
                items.append('|');
            }
            items.append(Codificador.codificar(it.getReferencia().getCodigo())).append(',')
                    .append(it.getCantidad()).append(',').append(it.getPrecioUnitario()).append(',')
                    .append(Codificador.codificar(it.getDescripcion()));
        }
        Diagnostico d = o.getDiagnostico();
        return unir(o.getCodigo(), o.getFechaIngreso().getTime(), o.getMotivoIngreso(), o.getEstado(),
                o.getCliente().getDocumento(), o.getVehiculo().getPlaca())
                + ";" + items + ";"
                + unir(o.getMecanico() == null ? "" : o.getMecanico().getLogin(), o.getKilometrajeIngreso(),
                        o.getNivelCombustible(), o.getObservaciones(), o.getFechaEntregaEstimada(),
                        d == null ? "" : d.getDescripcion(), d == null ? 0 : d.getFechaRegistro().getTime());
    }

    // ================================================================ AUXILIARES

    /** respaldo_original: se crea una sola vez. respaldo_ultimo: estado al abrir el programa. */
    private void respaldar() throws IOException {
        Path original = carpeta.resolve("respaldo_original");
        boolean crearOriginal = !Files.exists(original);
        Path ultimo = carpeta.resolve("respaldo_ultimo");
        for (String nombre : ARCHIVOS) {
            Path archivo = carpeta.resolve(nombre);
            if (Files.exists(archivo)) {
                Files.createDirectories(ultimo);
                Files.copy(archivo, ultimo.resolve(nombre), StandardCopyOption.REPLACE_EXISTING);
                if (crearOriginal) {
                    Files.createDirectories(original);
                    Files.copy(archivo, original.resolve(nombre));
                }
            }
        }
    }

    private void leer(String nombre, Consumer<String[]> lector) throws IOException {
        leerCrudo(nombre, p -> lector.accept(decodificar(p)));
    }

    private void leerCrudo(String nombre, Consumer<String[]> lector) throws IOException {
        Path archivo = carpeta.resolve(nombre);
        if (!Files.exists(archivo)) {
            return;
        }
        int numero = 0;
        for (String linea : Files.readAllLines(archivo, StandardCharsets.UTF_8)) {
            numero++;
            if (linea.isBlank()) {
                continue;
            }
            try {
                lector.accept(linea.split(";", -1));
            } catch (RuntimeException ex) {
                throw new IOException("Dato inválido en " + archivo + ", línea " + numero + ": " + ex.getMessage(), ex);
            }
        }
    }

    private <T> void escribir(String nombre, T[] registros, Function<T, String> formato) throws IOException {
        StringBuilder sb = new StringBuilder();
        for (T registro : registros) {
            sb.append(formato.apply(registro)).append('\n');
        }
        Files.writeString(carpeta.resolve(nombre + ".tmp"), sb.toString(), StandardCharsets.UTF_8);
    }

    private static String unir(Object... valores) {
        String[] textos = new String[valores.length];
        for (int i = 0; i < valores.length; i++) {
            textos[i] = Codificador.codificar(String.valueOf(valores[i]));
        }
        return String.join(";", textos);
    }

    private static String[] decodificar(String[] columnas) {
        String[] resultado = new String[columnas.length];
        for (int i = 0; i < columnas.length; i++) {
            resultado[i] = Codificador.decodificar(columnas[i]);
        }
        return resultado;
    }

    private static void exigirColumnas(String[] p, int... permitidas) {
        for (int n : permitidas) {
            if (p.length == n) {
                return;
            }
        }
        throw new IllegalArgumentException("número de columnas incorrecto (" + p.length + ")");
    }

    private static <T> T exigir(T objeto, String nombre) {
        if (objeto == null) {
            throw new IllegalArgumentException("referencia inexistente: " + nombre);
        }
        return objeto;
    }

    private static <T> T opcional(String clave, Function<String, T> buscador, String nombre) {
        return clave.isEmpty() ? null : exigir(buscador.apply(clave), nombre + " " + clave);
    }
}
