package modelo;

public enum EstadoOrden {
    EN_ESPERA,
    EN_DIAGNOSTICO,
    COTIZADA,
    APROBADA,
    LISTA_PARA_ENTREGA,
    FACTURADA,
    ANULADA;

    public boolean esFinal() {
        return this == FACTURADA || this == ANULADA;
    }

    /** Flujo permitido de una orden. No se pueden saltar etapas. */
    public boolean puedePasarA(EstadoOrden nuevo) {
        if (esFinal() || nuevo == null) {
            return false;
        }
        if (nuevo == ANULADA) {
            return true;
        }
        return switch (this) {
            case EN_ESPERA -> nuevo == EN_DIAGNOSTICO;
            case EN_DIAGNOSTICO -> nuevo == COTIZADA;
            case COTIZADA -> nuevo == APROBADA || nuevo == EN_DIAGNOSTICO;
            case APROBADA -> nuevo == LISTA_PARA_ENTREGA;
            case LISTA_PARA_ENTREGA -> nuevo == FACTURADA;
            default -> false;
        };
    }
}
