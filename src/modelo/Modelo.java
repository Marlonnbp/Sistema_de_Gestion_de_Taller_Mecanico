package modelo;

/** Modelo de vehículo; siempre pertenece a una marca. */
public class Modelo extends Entidad {

    private final String codigo;
    private Marca marca;
    private String nombre;
    private TipoVehiculo tipo;

    public Modelo(String codigo, Marca marca, String nombre, TipoVehiculo tipo) {
        this.codigo = codigo;
        this.marca = marca;
        this.nombre = nombre;
        this.tipo = tipo;
    }

    @Override
    public String getClave() { return codigo; }

    public String getCodigo() { return codigo; }
    public Marca getMarca() { return marca; }
    public String getNombre() { return nombre; }
    public TipoVehiculo getTipo() { return tipo; }

    public void setMarca(Marca marca) { this.marca = marca; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public void setTipo(TipoVehiculo tipo) { this.tipo = tipo; }

    public String getNombreCompleto() { return marca.getNombre() + " " + nombre; }

    @Override
    public String toString() { return getNombreCompleto(); }
}
