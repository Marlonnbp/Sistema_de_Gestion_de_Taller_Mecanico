package modelo;

public class Usuario extends Entidad {

    private final String login;
    private String nombreCompleto;
    private RolUsuario rol;
    private String sal;
    private String hashClave;
    private boolean debeCambiarClave;
    private int intentosFallidos;
    private long bloqueadoHasta;

    public Usuario(String login, String nombreCompleto, RolUsuario rol, String sal, String hashClave) {
        this.login = login;
        this.nombreCompleto = nombreCompleto;
        this.rol = rol;
        this.sal = sal;
        this.hashClave = hashClave;
        this.debeCambiarClave = true;
    }

    @Override
    public String getClave() { return login; }

    public String getLogin() { return login; }
    public String getNombreCompleto() { return nombreCompleto; }
    public RolUsuario getRol() { return rol; }
    public String getSal() { return sal; }
    public String getHashClave() { return hashClave; }
    public boolean isDebeCambiarClave() { return debeCambiarClave; }
    public int getIntentosFallidos() { return intentosFallidos; }
    public long getBloqueadoHasta() { return bloqueadoHasta; }

    public void setNombreCompleto(String nombreCompleto) { this.nombreCompleto = nombreCompleto; }
    public void setRol(RolUsuario rol) { this.rol = rol; }
    public void setDebeCambiarClave(boolean valor) { this.debeCambiarClave = valor; }
    public void setIntentosFallidos(int intentos) { this.intentosFallidos = intentos; }
    public void setBloqueadoHasta(long instante) { this.bloqueadoHasta = instante; }

    public void setCredencial(String sal, String hashClave) {
        this.sal = sal;
        this.hashClave = hashClave;
    }

    public boolean puede(Permiso permiso) {
        return isActivo() && rol.tiene(permiso);
    }

    public boolean estaBloqueado() {
        return bloqueadoHasta > System.currentTimeMillis();
    }

    @Override
    public String toString() { return nombreCompleto; }
}
