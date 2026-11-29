package modelo;

public enum TipoDocumento {
    DNI("[0-9]{8}", "El DNI debe tener exactamente 8 dígitos."),
    RUC("(10|15|16|17|20)[0-9]{9}", "El RUC debe tener 11 dígitos y empezar con 10, 15, 16, 17 o 20."),
    CE("[A-Z0-9]{8,12}", "El carné de extranjería debe tener de 8 a 12 caracteres.");

    private final String patron;
    private final String formato;

    TipoDocumento(String patron, String formato) {
        this.patron = patron;
        this.formato = formato;
    }

    public boolean esValido(String numero) {
        return numero.matches(patron);
    }

    public String getFormato() {
        return formato;
    }
}
