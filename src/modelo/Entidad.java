package modelo;

/** Base de los registros que admiten baja lógica. */
public abstract class Entidad implements Identificable {

    private boolean activo = true;

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }

    public String getEstadoTexto() {
        return activo ? "Activo" : "Inactivo";
    }
}
