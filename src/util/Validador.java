package util;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import modelo.TipoDocumento;

/** Validaciones compartidas por todos los gestores. */
public final class Validador {

    private static final DateTimeFormatter FECHA =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);

    private Validador() {
    }

    public static String requerido(String valor, String campo) {
        if (valor == null || valor.trim().isEmpty()) {
            throw new ReglaNegocioException("El campo '" + campo + "' es obligatorio.");
        }
        return valor.trim();
    }

    public static String opcional(String valor) {
        return valor == null ? "" : valor.trim();
    }

    public static String documento(TipoDocumento tipo, String valor) {
        if (tipo == null) {
            throw new ReglaNegocioException("Seleccione el tipo de documento.");
        }
        String doc = requerido(valor, "Número de documento").toUpperCase();
        if (!tipo.esValido(doc)) {
            throw new ReglaNegocioException(tipo.getFormato());
        }
        return doc;
    }

    public static String telefono(String valor) {
        String tel = requerido(valor, "Teléfono").replace(" ", "");
        if (!tel.matches("\\+?[0-9]{7,15}")) {
            throw new ReglaNegocioException("El teléfono debe tener entre 7 y 15 dígitos.");
        }
        return tel;
    }

    /** El correo es opcional, pero si se escribe debe tener un formato válido. */
    public static String correo(String valor) {
        String correo = opcional(valor).toLowerCase();
        if (!correo.isEmpty() && !correo.matches("[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+")) {
            throw new ReglaNegocioException("El correo no tiene un formato válido.");
        }
        return correo;
    }

    /** Normaliza la placa a mayúsculas y agrega el guion en las placas de 6 caracteres. */
    public static String placa(String valor) {
        String placa = requerido(valor, "Placa").toUpperCase().replace(" ", "");
        if (placa.matches("[A-Z0-9]{6}")) {
            placa = placa.substring(0, 3) + "-" + placa.substring(3);
        }
        if (!placa.matches("[A-Z0-9]{2,4}-[A-Z0-9]{2,4}")) {
            throw new ReglaNegocioException("Placa no válida. Ejemplo: ABC-123.");
        }
        return placa;
    }

    /** El VIN es opcional; si se escribe debe tener 17 caracteres (sin I, O ni Q). */
    public static String vin(String valor) {
        String vin = opcional(valor).toUpperCase();
        if (!vin.isEmpty() && !vin.matches("[A-HJ-NPR-Z0-9]{17}")) {
            throw new ReglaNegocioException("El VIN debe tener 17 caracteres y no usa las letras I, O ni Q.");
        }
        return vin;
    }

    public static int entero(String valor, String campo, int minimo, int maximo) {
        try {
            int n = Integer.parseInt(requerido(valor, campo));
            if (n < minimo || n > maximo) {
                throw new ReglaNegocioException("'" + campo + "' debe estar entre " + minimo + " y " + maximo + ".");
            }
            return n;
        } catch (NumberFormatException ex) {
            throw new ReglaNegocioException("'" + campo + "' debe ser un número entero.");
        }
    }

    public static double monto(String valor, String campo) {
        try {
            double n = Double.parseDouble(requerido(valor, campo).replace(',', '.'));
            if (!Double.isFinite(n) || n < 0) {
                throw new ReglaNegocioException("'" + campo + "' no puede ser negativo.");
            }
            return redondear(n);
        } catch (NumberFormatException ex) {
            throw new ReglaNegocioException("'" + campo + "' debe ser un número.");
        }
    }

    /** Fecha opcional en formato dd/MM/aaaa. Si se escribe, no puede ser anterior a hoy. */
    public static String fechaFutura(String valor, String campo) {
        String texto = opcional(valor);
        if (texto.isEmpty()) {
            return texto;
        }
        try {
            if (LocalDate.parse(texto, FECHA).isBefore(LocalDate.now())) {
                throw new ReglaNegocioException("'" + campo + "' no puede ser anterior a hoy.");
            }
            return texto;
        } catch (DateTimeParseException ex) {
            throw new ReglaNegocioException("'" + campo + "' debe tener el formato dd/mm/aaaa.");
        }
    }

    public static double redondear(double valor) {
        return Math.round(valor * 100.0) / 100.0;
    }
}
