package modelo;

import java.util.Date;
import util.ReglaNegocioException;
import util.Validador;

public class OrdenTrabajo implements Identificable {

    private static final int MAX_ITEMS = 50;
    public static final double TASA_IGV = 0.18;

    private final String codigo;
    private final Cliente cliente;
    private final Vehiculo vehiculo;
    private final String motivoIngreso;
    private final ItemCotizacion[] items = new ItemCotizacion[MAX_ITEMS];
    private int cantidadItems;
    private Date fechaIngreso = new Date();
    private EstadoOrden estado = EstadoOrden.EN_ESPERA;

    // Datos de recepción y atención
    private int kilometrajeIngreso;
    private NivelCombustible nivelCombustible = NivelCombustible.NO_REGISTRADO;
    private String observaciones = "";
    private String fechaEntregaEstimada = "";
    private Usuario mecanico;
    private Diagnostico diagnostico;

    public OrdenTrabajo(String codigo, String motivoIngreso, Cliente cliente, Vehiculo vehiculo) {
        this.codigo = codigo;
        this.motivoIngreso = motivoIngreso;
        this.cliente = cliente;
        this.vehiculo = vehiculo;
    }

    @Override
    public String getClave() { return codigo; }

    public String getCodigo() { return codigo; }
    public Date getFechaIngreso() { return fechaIngreso; }
    public String getMotivoIngreso() { return motivoIngreso; }
    public EstadoOrden getEstado() { return estado; }
    public int getCantidadItems() { return cantidadItems; }
    public ItemCotizacion getItem(int indice) { return items[indice]; }
    public Cliente getCliente() { return cliente; }
    public Vehiculo getVehiculo() { return vehiculo; }
    public int getKilometrajeIngreso() { return kilometrajeIngreso; }
    public NivelCombustible getNivelCombustible() { return nivelCombustible; }
    public String getObservaciones() { return observaciones; }
    public String getFechaEntregaEstimada() { return fechaEntregaEstimada; }
    public Usuario getMecanico() { return mecanico; }
    public Diagnostico getDiagnostico() { return diagnostico; }

    public void setFechaIngreso(Date fecha) { this.fechaIngreso = fecha; }

    public void registrarRecepcion(int km, NivelCombustible nivel, String observaciones, String fechaEntrega) {
        this.kilometrajeIngreso = km;
        this.nivelCombustible = nivel;
        this.observaciones = observaciones;
        this.fechaEntregaEstimada = fechaEntrega;
    }

    public void asignarMecanico(Usuario mecanico) {
        exigirActiva();
        this.mecanico = mecanico;
    }

    public void registrarDiagnostico(String descripcion) {
        if (estado != EstadoOrden.EN_DIAGNOSTICO && estado != EstadoOrden.COTIZADA) {
            throw new ReglaNegocioException("El diagnóstico solo se registra con la orden EN_DIAGNOSTICO o COTIZADA.");
        }
        if (diagnostico == null) {
            diagnostico = new Diagnostico(descripcion);
        } else {
            diagnostico.actualizar(descripcion);
        }
    }

    /** Agrega un ítem a la cotización; si ya estaba, suma la cantidad. */
    public void agregarItem(ItemCatalogo item, int cantidad) {
        exigirCotizable();
        if (diagnostico == null) {
            throw new ReglaNegocioException("Registre el diagnóstico antes de cotizar.");
        }
        if (cantidad <= 0) {
            throw new ReglaNegocioException("La cantidad debe ser mayor que cero.");
        }
        int posicion = -1;
        for (int i = 0; i < cantidadItems; i++) {
            if (items[i].getReferencia() == item) {
                posicion = i;
            }
        }
        int total = cantidad + (posicion >= 0 ? items[posicion].getCantidad() : 0);
        if (item instanceof Repuesto r && !r.hayStock(total)) {
            throw new ReglaNegocioException("Stock insuficiente de " + r.getNombre() + ". Disponible: " + r.getStock() + ".");
        }
        if (posicion >= 0) {
            items[posicion].setCantidad(total);
        } else if (cantidadItems < MAX_ITEMS) {
            items[cantidadItems++] = new ItemCotizacion(item, cantidad);
        } else {
            throw new ReglaNegocioException("La orden alcanzó el máximo de " + MAX_ITEMS + " ítems.");
        }
        estado = EstadoOrden.COTIZADA;
    }

    public void quitarItem(int indice) {
        exigirCotizable();
        if (indice < 0 || indice >= cantidadItems) {
            throw new ReglaNegocioException("Seleccione un ítem de la cotización.");
        }
        for (int i = indice; i < cantidadItems - 1; i++) {
            items[i] = items[i + 1];
        }
        items[--cantidadItems] = null;
        if (cantidadItems == 0) {
            estado = EstadoOrden.EN_DIAGNOSTICO;
        }
    }

    public void cambiarEstado(EstadoOrden nuevo) {
        if (!estado.puedePasarA(nuevo)) {
            throw new ReglaNegocioException("No se puede pasar de " + estado + " a " + nuevo + ".");
        }
        if (nuevo == EstadoOrden.EN_DIAGNOSTICO && mecanico == null) {
            throw new ReglaNegocioException("Asigne un mecánico antes de iniciar el diagnóstico.");
        }
        if ((nuevo == EstadoOrden.COTIZADA || nuevo == EstadoOrden.APROBADA || nuevo == EstadoOrden.FACTURADA)
                && cantidadItems == 0) {
            throw new ReglaNegocioException("La orden no tiene servicios ni repuestos cotizados.");
        }
        if (nuevo == EstadoOrden.APROBADA) {
            descontarStock();
        }
        if (nuevo == EstadoOrden.ANULADA
                && (estado == EstadoOrden.APROBADA || estado == EstadoOrden.LISTA_PARA_ENTREGA)) {
            reponerStock();
        }
        estado = nuevo;
    }

    /** Descuenta todo o nada: primero comprueba el stock de todos los repuestos. */
    private void descontarStock() {
        for (int i = 0; i < cantidadItems; i++) {
            if (items[i].getReferencia() instanceof Repuesto r && !r.hayStock(cantidadDe(r))) {
                throw new ReglaNegocioException("No se puede aprobar: stock insuficiente de " + r.getNombre()
                        + " (disponible: " + r.getStock() + ", requerido: " + cantidadDe(r) + ").");
            }
        }
        for (int i = 0; i < cantidadItems; i++) {
            if (items[i].getReferencia() instanceof Repuesto r) {
                r.descontarStock(items[i].getCantidad());
            }
        }
    }

    private int cantidadDe(ItemCatalogo item) {
        int total = 0;
        for (int i = 0; i < cantidadItems; i++) {
            if (items[i].getReferencia() == item) {
                total += items[i].getCantidad();
            }
        }
        return total;
    }

    private void reponerStock() {
        for (int i = 0; i < cantidadItems; i++) {
            if (items[i].getReferencia() instanceof Repuesto r) {
                r.reponerStock(items[i].getCantidad());
            }
        }
    }

    private void exigirActiva() {
        if (!estaActiva()) {
            throw new ReglaNegocioException("La orden " + codigo + " ya está cerrada.");
        }
    }

    private void exigirCotizable() {
        if (estado != EstadoOrden.EN_DIAGNOSTICO && estado != EstadoOrden.COTIZADA) {
            throw new ReglaNegocioException("Solo se cotiza con la orden EN_DIAGNOSTICO o COTIZADA. Estado actual: " + estado + ".");
        }
    }

    public double calcularSubtotal() {
        double subtotal = 0;
        for (int i = 0; i < cantidadItems; i++) {
            subtotal += items[i].calcularSubtotal();
        }
        return Validador.redondear(subtotal);
    }

    public double calcularIGV() {
        return Validador.redondear(calcularSubtotal() * TASA_IGV);
    }

    public double calcularTotal() {
        return Validador.redondear(calcularSubtotal() + calcularIGV());
    }

    public boolean estaActiva() {
        return !estado.esFinal();
    }

    // ---------- Solo para la carga desde archivo (sin efectos sobre el stock) ----------

    public void restaurar(EstadoOrden estado, Usuario mecanico, Diagnostico diagnostico) {
        this.estado = estado;
        this.mecanico = mecanico;
        this.diagnostico = diagnostico;
    }

    public void cargarItemHistorico(ItemCotizacion item) {
        if (cantidadItems >= MAX_ITEMS) {
            throw new IllegalArgumentException("La orden " + codigo + " supera el máximo de ítems.");
        }
        items[cantidadItems++] = item;
    }
}
