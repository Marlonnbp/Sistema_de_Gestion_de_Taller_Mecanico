package util;

/** Protege los separadores de los archivos .txt (; | , y saltos de línea). */
public final class Codificador {

    private Codificador() {
    }

    public static String codificar(String texto) {
        if (texto == null) {
            return "";
        }
        return texto.replace("%", "%25").replace(";", "%3B").replace("|", "%7C")
                .replace(",", "%2C").replace("\r", "").replace("\n", "%0A");
    }

    public static String decodificar(String texto) {
        return texto.replace("%0A", "\n").replace("%2C", ",").replace("%7C", "|")
                .replace("%3B", ";").replace("%25", "%");
    }
}
