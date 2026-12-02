package gestores;

import modelo.ItemCatalogo;
import modelo.Modelo;
import modelo.Proveedor;
import modelo.Repuesto;
import modelo.Servicio;
import util.ReglaNegocioException;
import util.Validador;

/** Catálogo polimórfico de repuestos y servicios. */
public class Catalogo extends GestorEntidades<ItemCatalogo> {

    public Catalogo() {
        super(ItemCatalogo[]::new);
    }

    public Servicio registrarServicio(String codigo, String nombre, String precio) {
        String id = validarCodigo(codigo);
        Servicio s = new Servicio(id, Validador.requerido(nombre, "Nombre"), validarPrecio(precio));
        agregar(s);
        return s;
    }

    public Repuesto registrarRepuesto(String codigo, String nombre, String precio, String stock, String stockMinimo,
            Proveedor proveedor, Modelo compatible) {
        String id = validarCodigo(codigo);
        Repuesto r = new Repuesto(id, Validador.requerido(nombre, "Nombre"), validarPrecio(precio),
                Validador.entero(stock, "Stock", 0, 1_000_000));
        r.setStockMinimo(Validador.entero(stockMinimo, "Stock mínimo", 0, 1_000_000));
        r.setProveedor(proveedor);
        r.setModeloCompatible(compatible);
        agregar(r);
        return r;
    }

    public void actualizarServicio(String codigo, String nombre, String precio) {
        ItemCatalogo item = obtener(codigo);
        String nombreValido = Validador.requerido(nombre, "Nombre");
        double precioValido = validarPrecio(precio);
        item.setNombre(nombreValido);
        item.setPrecio(precioValido);
    }

    public void actualizarRepuesto(String codigo, String nombre, String precio, String stock, String stockMinimo,
            Proveedor proveedor, Modelo compatible) {
        if (!(obtener(codigo) instanceof Repuesto r)) {
            throw new ReglaNegocioException("El ítem " + codigo + " no es un repuesto.");
        }
        int stockValido = Validador.entero(stock, "Stock", 0, 1_000_000);
        int minimo = Validador.entero(stockMinimo, "Stock mínimo", 0, 1_000_000);
        actualizarServicio(codigo, nombre, precio);
        r.setStock(stockValido);
        r.setStockMinimo(minimo);
        r.setProveedor(proveedor);
        r.setModeloCompatible(compatible);
    }

    public void darBaja(String codigo) {
        obtener(codigo).setActivo(false);
    }

    public void reactivar(String codigo) {
        ItemCatalogo item = leerCualquiera(codigo);
        if (item == null || item.isActivo()) {
            throw new ReglaNegocioException("Seleccione un ítem inactivo.");
        }
        if (item instanceof Repuesto r) {
            // No se conservan referencias a proveedores o modelos dados de baja
            if (r.getProveedor() != null && !r.getProveedor().isActivo()) {
                r.setProveedor(null);
            }
            if (r.getModeloCompatible() != null && !r.getModeloCompatible().isActivo()) {
                throw new ReglaNegocioException("Reactive primero el modelo compatible del repuesto.");
            }
        }
        item.setActivo(true);
    }

    /** Servicios y repuestos que se pueden cotizar para un modelo de vehículo. */
    public ItemCatalogo[] listarCompatibles(Modelo modelo) {
        return filtrar(i -> i.isActivo() && (!(i instanceof Repuesto r) || r.esCompatible(modelo)));
    }

    public Repuesto[] listarRepuestos() {
        ItemCatalogo[] lista = filtrar(i -> i.isActivo() && i instanceof Repuesto);
        Repuesto[] repuestos = new Repuesto[lista.length];
        for (int i = 0; i < lista.length; i++) {
            repuestos[i] = (Repuesto) lista[i];
        }
        return repuestos;
    }

    public ItemCatalogo[] buscar(String criterio, boolean incluirInactivos) {
        return filtrar(i -> (incluirInactivos || i.isActivo())
                && (contiene(i.getCodigo(), criterio) || contiene(i.getNombre(), criterio)));
    }

    // ---------- Repuestos alternativos (grafo no dirigido) ----------

    private Repuesto exigirRepuesto(String codigo) {
        if (!(obtener(codigo) instanceof Repuesto r)) {
            throw new ReglaNegocioException("El ítem " + codigo + " no es un repuesto.");
        }
        return r;
    }

    /** Declara que dos repuestos son equivalentes. La relación es simétrica. */
    public void vincularAlternativo(String codigoA, String codigoB) {
        Repuesto a = exigirRepuesto(codigoA);
        Repuesto b = exigirRepuesto(codigoB);
        if (a == b) {
            throw new ReglaNegocioException("Un repuesto no puede ser alternativo de sí mismo.");
        }
        if (a.tieneAlternativo(b)) {
            throw new ReglaNegocioException("Ya están vinculados como alternativos.");
        }
        a.agregarAlternativo(b);
        b.agregarAlternativo(a);
    }

    public void desvincularAlternativo(String codigoA, String codigoB) {
        Repuesto a = exigirRepuesto(codigoA);
        Repuesto b = exigirRepuesto(codigoB);
        a.quitarAlternativo(b);
        b.quitarAlternativo(a);
    }

    /** Pares (A, B) con A &lt; B, sin repetir, para guardarlos. Incluye repuestos inactivos. */
    public Repuesto[][] paresAlternativos() {
        java.util.List<Repuesto[]> pares = new java.util.ArrayList<>();
        for (ItemCatalogo i : listarTodos()) {
            if (i instanceof Repuesto a) {
                for (Repuesto b : a.getAlternativos()) {
                    if (a.getCodigo().compareToIgnoreCase(b.getCodigo()) < 0) {
                        pares.add(new Repuesto[]{a, b});
                    }
                }
            }
        }
        return pares.toArray(new Repuesto[0][]);
    }

    /**
     * Búsqueda en anchura (BFS) en el grafo de alternativos: encuentra los repuestos activos,
     * compatibles con el modelo y con stock suficiente, de los más cercanos a los más lejanos.
     * Complejidad O(V + E). También recorre alternativos de alternativos.
     */
    public Repuesto[] buscarAlternativas(Repuesto origen, int cantidad, Modelo modelo) {
        estructuras.TablaHash<Boolean> visitados = new estructuras.TablaHash<>();
        Repuesto[] cola = new Repuesto[Math.max(1, getCantidad())];
        int cabeza = 0, fin = 0;
        cola[fin++] = origen;
        visitados.poner(origen.getCodigo(), true);
        Repuesto[] encontrados = new Repuesto[0];
        while (cabeza < fin) {
            Repuesto actual = cola[cabeza++];
            for (Repuesto vecino : actual.getAlternativos()) {
                if (visitados.contiene(vecino.getCodigo())) {
                    continue;
                }
                visitados.poner(vecino.getCodigo(), true);
                cola[fin++] = vecino;
                if (vecino.isActivo() && (modelo == null || vecino.esCompatible(modelo)) && vecino.hayStock(cantidad)) {
                    encontrados = java.util.Arrays.copyOf(encontrados, encontrados.length + 1);
                    encontrados[encontrados.length - 1] = vecino;
                }
            }
        }
        return encontrados;
    }

    private String validarCodigo(String codigo) {
        String id = Validador.requerido(codigo, "Código").toUpperCase();
        if (!id.matches("[A-Z0-9-]{2,20}")) {
            throw new ReglaNegocioException("El código solo admite letras, números y guiones (2 a 20).");
        }
        exigirClaveLibre(id);
        return id;
    }

    private double validarPrecio(String precio) {
        double valor = Validador.monto(precio, "Precio");
        if (valor <= 0) {
            throw new ReglaNegocioException("El precio debe ser mayor que cero.");
        }
        return valor;
    }
}
