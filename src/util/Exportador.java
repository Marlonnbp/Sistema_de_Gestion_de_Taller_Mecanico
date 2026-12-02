package util;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Exporta tablas a CSV compatible con Excel (UTF-8 con BOM y separador ';'). */
public final class Exportador {

    private Exportador() {
    }

    public static void csv(Path destino, String[] columnas, Object[][] filas) throws IOException {
        StringBuilder sb = new StringBuilder("\uFEFF");
        sb.append(linea(columnas)).append("\r\n");
        for (Object[] fila : filas) {
            sb.append(linea(fila)).append("\r\n");
        }
        Files.writeString(destino, sb.toString(), StandardCharsets.UTF_8);
    }

    static String linea(Object[] valores) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < valores.length; i++) {
            if (i > 0) {
                sb.append(';');
            }
            sb.append(celda(valores[i]));
        }
        return sb.toString();
    }

    /** Entrecomilla si hace falta y neutraliza fórmulas (=, +, -, @) para evitar inyección en Excel. */
    static String celda(Object valor) {
        String t = valor == null ? "" : valor.toString();
        if (!t.isEmpty() && "=+@".indexOf(t.charAt(0)) >= 0) {
            t = "'" + t;
        }
        if (t.contains(";") || t.contains("\"") || t.contains("\n") || t.contains("\r")) {
            t = "\"" + t.replace("\"", "\"\"") + "\"";
        }
        return t;
    }
}
