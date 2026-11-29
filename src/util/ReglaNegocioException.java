package util;

/** Se lanza cuando una operación incumple una regla del taller. El mensaje se muestra al usuario. */
public class ReglaNegocioException extends RuntimeException {

    public ReglaNegocioException(String mensaje) {
        super(mensaje);
    }
}
