package gestores;

import java.util.Comparator;
import java.util.Date;
import modelo.RegistroAuditoria;

/** Bitácora de acciones: quién hizo qué y cuándo. Solo se puede agregar y consultar. */
public class GestorAuditoria extends GestorArreglo<RegistroAuditoria> {

    public GestorAuditoria() {
        super(RegistroAuditoria[]::new);
    }

    public RegistroAuditoria registrar(String usuario, String modulo, String detalle) {
        RegistroAuditoria r = new RegistroAuditoria(siguienteCodigo("AUD"), new Date(),
                usuario == null ? "-" : usuario, modulo, detalle == null ? "" : detalle);
        agregar(r);
        return r;
    }

    /** Más recientes primero, filtrados por texto (usuario, módulo o detalle). */
    public RegistroAuditoria[] buscar(String criterio) {
        RegistroAuditoria[] lista = filtrar(r -> criterio.isBlank() || contiene(r.getUsuario(), criterio)
                || contiene(r.getModulo(), criterio) || contiene(r.getDetalle(), criterio));
        return estructuras.Ordenador.mergeSort(lista,
                Comparator.comparing(RegistroAuditoria::getFecha).reversed());
    }
}
