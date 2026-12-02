package persistencia;

import gestores.Taller;
import java.io.IOException;

/** Contrato común de almacenamiento: permite usar archivos .txt o base de datos sin cambiar la interfaz. */
public interface Persistencia {

    /** Carga todos los datos en el taller. Ante datos dañados lanza IOException sin modificar nada guardado. */
    void cargar(Taller taller) throws IOException;

    /** Guarda el estado completo del taller de forma atómica. */
    void guardar(Taller taller) throws IOException;
}
