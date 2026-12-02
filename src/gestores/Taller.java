package gestores;

import modelo.Cliente;
import modelo.EstadoOrden;
import modelo.Marca;
import modelo.Modelo;
import modelo.NivelCombustible;
import modelo.OrdenTrabajo;
import modelo.Permiso;
import modelo.Proveedor;
import modelo.Repuesto;
import modelo.RolUsuario;
import modelo.TipoVehiculo;
import modelo.Usuario;
import modelo.Vehiculo;
import util.ReglaNegocioException;
import util.Validador;

/** Reúne los gestores y aplica las reglas que involucran a más de uno. */
public class Taller {

    private final GestorUsuarios usuarios = new GestorUsuarios();
    private final GestorClientes clientes = new GestorClientes();
    private final GestorProveedores proveedores = new GestorProveedores();
    private final GestorMarcas marcas = new GestorMarcas();
    private final GestorModelos modelos = new GestorModelos();
    private final GestorVehiculos vehiculos = new GestorVehiculos();
    private final Catalogo catalogo = new Catalogo();
    private final GestorOrdenes ordenes = new GestorOrdenes();
    private final HistorialFacturas facturas = new HistorialFacturas();
    private final GestorCompras compras = new GestorCompras();
    private final GestorAuditoria auditoria = new GestorAuditoria();

    public GestorUsuarios getUsuarios() { return usuarios; }
    public GestorClientes getClientes() { return clientes; }
    public GestorProveedores getProveedores() { return proveedores; }
    public GestorMarcas getMarcas() { return marcas; }
    public GestorModelos getModelos() { return modelos; }
    public GestorVehiculos getVehiculos() { return vehiculos; }
    public Catalogo getCatalogo() { return catalogo; }
    public GestorOrdenes getOrdenes() { return ordenes; }
    public HistorialFacturas getFacturas() { return facturas; }
    public GestorCompras getCompras() { return compras; }
    public GestorAuditoria getAuditoria() { return auditoria; }

    /** Modelo en el que se especializa el taller; se usa también para los vehículos antiguos. */
    public Modelo modeloPorDefecto() {
        if (modelos.getCantidad() == 0) {
            Marca toyota = marcas.buscar("Toyota", true).length > 0 ? marcas.buscar("Toyota", true)[0]
                    : marcas.crear("Toyota");
            modelos.crear(toyota, "Corolla Cross 2.0 CVT", TipoVehiculo.SUV);
        }
        return modelos.listarTodos()[0];
    }

    // ---------- Bajas y reactivaciones con dependencias ----------

    public void darBajaCliente(String documento) {
        Cliente c = clientes.obtener(documento);
        if (ordenes.tieneOrdenesActivas(c)) {
            throw new ReglaNegocioException("El cliente tiene órdenes de trabajo activas.");
        }
        for (Vehiculo v : vehiculos.listarPorCliente(c)) {
            v.setActivo(false);
        }
        c.setActivo(false);
    }

    public void reactivarCliente(String documento) {
        Cliente c = clientes.leerCualquiera(documento);
        if (c == null || c.isActivo()) {
            throw new ReglaNegocioException("Seleccione un cliente inactivo.");
        }
        c.setActivo(true);
    }

    public void darBajaVehiculo(String placa) {
        Vehiculo v = vehiculos.obtener(placa);
        if (ordenes.tieneOrdenActiva(v)) {
            throw new ReglaNegocioException("El vehículo tiene una orden de trabajo activa.");
        }
        v.setActivo(false);
    }

    public void reactivarVehiculo(String placa) {
        Vehiculo v = vehiculos.leerCualquiera(placa);
        if (v == null || v.isActivo()) {
            throw new ReglaNegocioException("Seleccione un vehículo inactivo.");
        }
        if (!v.getPropietario().isActivo() || !v.getModelo().isActivo()) {
            throw new ReglaNegocioException("Reactive primero al propietario y al modelo del vehículo.");
        }
        v.setActivo(true);
    }

    /** Actualiza un vehículo impidiendo cambiar de dueño mientras está en el taller. */
    public void exigirCambioDeDuenoPermitido(String placa, Cliente nuevo) {
        Vehiculo v = vehiculos.obtener(placa);
        if (v.getPropietario() != nuevo && ordenes.tieneOrdenActiva(v)) {
            throw new ReglaNegocioException("No se puede cambiar el propietario mientras hay una orden activa.");
        }
    }

    public void darBajaMarca(String codigo) {
        Marca m = marcas.obtener(codigo);
        if (vehiculos.existe(v -> v.isActivo() && v.getModelo().getMarca() == m)) {
            throw new ReglaNegocioException("Hay vehículos activos de la marca " + m + ".");
        }
        for (Modelo modelo : modelos.listarPorMarca(m)) {
            exigirSinRepuestos(modelo);
        }
        for (Modelo modelo : modelos.listarPorMarca(m)) {
            modelo.setActivo(false);
        }
        m.setActivo(false);
    }

    public void reactivarMarca(String codigo) {
        Marca m = marcas.leerCualquiera(codigo);
        if (m == null || m.isActivo()) {
            throw new ReglaNegocioException("Seleccione una marca inactiva.");
        }
        m.setActivo(true);
    }

    public void darBajaModelo(String codigo) {
        Modelo m = modelos.obtener(codigo);
        if (vehiculos.existe(v -> v.isActivo() && v.getModelo() == m)) {
            throw new ReglaNegocioException("Hay vehículos activos del modelo " + m + ".");
        }
        exigirSinRepuestos(m);
        m.setActivo(false);
    }

    private void exigirSinRepuestos(Modelo m) {
        for (Repuesto r : catalogo.listarRepuestos()) {
            if (r.getModeloCompatible() == m) {
                throw new ReglaNegocioException("El repuesto " + r.getCodigo() + " está asociado al modelo " + m + ".");
            }
        }
    }

    public void reactivarModelo(String codigo) {
        Modelo m = modelos.leerCualquiera(codigo);
        if (m == null || m.isActivo()) {
            throw new ReglaNegocioException("Seleccione un modelo inactivo.");
        }
        if (!m.getMarca().isActivo()) {
            throw new ReglaNegocioException("Reactive primero la marca " + m.getMarca() + ".");
        }
        m.setActivo(true);
    }

    public void darBajaProveedor(String ruc) {
        Proveedor p = proveedores.obtener(ruc);
        for (Repuesto r : catalogo.listarRepuestos()) {
            if (r.getProveedor() == p) {
                throw new ReglaNegocioException("El proveedor abastece el repuesto " + r.getCodigo()
                        + ". Asigne otro proveedor en el catálogo antes de darlo de baja.");
            }
        }
        p.setActivo(false);
    }

    public void reactivarProveedor(String ruc) {
        Proveedor p = proveedores.leerCualquiera(ruc);
        if (p == null || p.isActivo()) {
            throw new ReglaNegocioException("Seleccione un proveedor inactivo.");
        }
        p.setActivo(true);
    }

    public void actualizarUsuario(String login, String nombre, RolUsuario rol, Usuario actor) {
        Usuario u = usuarios.obtener(login);
        if (u.getRol() != rol && ordenes.tieneOrdenesActivas(u)) {
            throw new ReglaNegocioException("No se puede cambiar el rol: tiene órdenes activas asignadas.");
        }
        usuarios.actualizar(login, nombre, rol, actor);
    }

    public void darBajaUsuario(String login, Usuario actor) {
        if (ordenes.tieneOrdenesActivas(usuarios.obtener(login))) {
            throw new ReglaNegocioException("El usuario tiene órdenes activas asignadas. Reasígnelas primero.");
        }
        usuarios.darBaja(login, actor);
    }

    // ---------- Órdenes de trabajo ----------

    public OrdenTrabajo abrirOrden(Usuario actor, Vehiculo v, String motivo, String km, NivelCombustible nivel,
            String observaciones, String fechaEntrega) {
        exigir(actor, Permiso.RECEPCION);
        if (v == null || !v.isActivo() || !v.getPropietario().isActivo()) {
            throw new ReglaNegocioException("Seleccione un vehículo activo de un cliente activo.");
        }
        if (ordenes.tieneOrdenActiva(v)) {
            throw new ReglaNegocioException("El vehículo " + v.getPlaca() + " ya tiene una orden activa.");
        }
        String motivoValido = Validador.requerido(motivo, "Motivo de ingreso");
        int kilometraje = Validador.entero(km, "Kilometraje de ingreso", v.getKilometraje(), GestorVehiculos.KM_MAXIMO);
        String fecha = Validador.fechaFutura(fechaEntrega, "Entrega estimada");
        OrdenTrabajo o = ordenes.crear(v.getPropietario(), v, motivoValido);
        o.registrarRecepcion(kilometraje, nivel == null ? NivelCombustible.NO_REGISTRADO : nivel,
                Validador.opcional(observaciones), fecha);
        v.actualizarKilometraje(kilometraje);
        return o;
    }

    /** Recepción asigna a cualquier mecánico; un mecánico solo puede tomar una orden libre. */
    public void asignarMecanico(Usuario actor, OrdenTrabajo o, Usuario mecanico) {
        if (!actor.puede(Permiso.RECEPCION)) {
            exigir(actor, Permiso.TRABAJO_TECNICO);
            if (mecanico != actor || (o.getMecanico() != null && o.getMecanico() != actor)) {
                throw new ReglaNegocioException("Solo puede tomar órdenes sin mecánico asignado.");
            }
        }
        if (mecanico == null || !mecanico.isActivo() || mecanico.getRol() != RolUsuario.MECANICO) {
            throw new ReglaNegocioException("Seleccione un usuario activo con rol MECANICO.");
        }
        o.asignarMecanico(mecanico);
    }

    /** Comprueba que el usuario pueda hacer trabajo técnico en esa orden. */
    public void exigirTrabajoTecnico(Usuario actor, OrdenTrabajo o) {
        exigir(actor, Permiso.TRABAJO_TECNICO);
        if (actor.getRol() == RolUsuario.MECANICO && o.getMecanico() != actor) {
            throw new ReglaNegocioException("Esta orden no está asignada a usted.");
        }
    }

    public void cambiarEstado(Usuario actor, OrdenTrabajo o, EstadoOrden nuevo) {
        if (nuevo == EstadoOrden.APROBADA || nuevo == EstadoOrden.FACTURADA || nuevo == EstadoOrden.ANULADA) {
            exigir(actor, Permiso.RECEPCION);
        } else if (!actor.puede(Permiso.RECEPCION)) {
            exigirTrabajoTecnico(actor, o);
        }
        o.cambiarEstado(nuevo);
    }

    public static void exigir(Usuario actor, Permiso permiso) {
        if (actor == null || !actor.puede(permiso)) {
            throw new ReglaNegocioException("Su rol no tiene permiso para esta operación.");
        }
    }
}
