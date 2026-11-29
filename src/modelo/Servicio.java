package modelo;

public class Servicio extends ItemCatalogo {

    public Servicio(String codigo, String nombre, double precio) {
        super(codigo, nombre, precio);
    }

    @Override
    public String getTipo() {
        return "SERVICIO";
    }

    @Override
    public String toLinea() {
        return getTipo() + ";" + lineaBase();
    }
}
