package modelo;

public enum Permiso {
    GESTIONAR_USUARIOS,
    GESTIONAR_CLIENTES,
    GESTIONAR_VEHICULOS,
    GESTIONAR_MARCAS,
    GESTIONAR_CATALOGO,
    GESTIONAR_PROVEEDORES,
    /** Abrir, asignar, aprobar, facturar y anular órdenes. */
    RECEPCION,
    /** Diagnosticar, cotizar y marcar vehículos como listos. */
    TRABAJO_TECNICO
}
