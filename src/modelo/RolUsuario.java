package modelo;

public enum RolUsuario {
    ADMINISTRADOR(Permiso.values()),
    RECEPCIONISTA(new Permiso[]{Permiso.GESTIONAR_CLIENTES, Permiso.GESTIONAR_VEHICULOS,
        Permiso.GESTIONAR_MARCAS, Permiso.RECEPCION}),
    MECANICO(new Permiso[]{Permiso.TRABAJO_TECNICO});

    private final Permiso[] permisos;

    RolUsuario(Permiso[] permisos) {
        this.permisos = permisos;
    }

    public boolean tiene(Permiso permiso) {
        for (Permiso p : permisos) {
            if (p == permiso) {
                return true;
            }
        }
        return false;
    }
}
