package modelo;

import util.Codificador;

public abstract class ItemCatalogo extends Entidad {

    private final String codigo;
    private String nombre;
    private double precio;

    public ItemCatalogo(String codigo, String nombre, double precio) {
        if (codigo == null || codigo.trim().isEmpty()) {
            throw new IllegalArgumentException("El código es obligatorio.");
        }
        this.codigo = codigo.trim();
        setNombre(nombre);
        setPrecio(precio);
    }

    @Override
    public String getClave() { return codigo; }

    public String getCodigo() { return codigo; }
    public String getNombre() { return nombre; }
    public double getPrecio() { return precio; }

    public void setNombre(String nombre) {
        if (nombre == null || nombre.trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre es obligatorio.");
        }
        this.nombre = nombre.trim();
    }

    public void setPrecio(double precio) {
        if (precio < 0) {
            throw new IllegalArgumentException("El precio no puede ser negativo.");
        }
        this.precio = precio;
    }

    public abstract String getTipo();

    public abstract String toLinea();

    protected String lineaBase() {
        return Codificador.codificar(codigo) + ";" + Codificador.codificar(nombre) + ";" + precio + ";" + isActivo();
    }

    @Override
    public String toString() {
        return "[" + codigo + "] " + nombre + " - S/ " + String.format("%.2f", precio);
    }
}
