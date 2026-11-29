package modelo;

public class Vehiculo extends Entidad {

    private final String placa;
    private Modelo modelo;
    private int anio;
    private String color;
    private int kilometraje;
    private String vin;
    private TipoCombustible combustible;
    private Transmision transmision;
    private Cliente propietario;

    public Vehiculo(String placa, Modelo modelo, int anio, String color, int kilometraje, String vin,
            TipoCombustible combustible, Transmision transmision, Cliente propietario) {
        this.placa = placa;
        this.modelo = modelo;
        this.anio = anio;
        this.color = color;
        this.kilometraje = kilometraje;
        this.vin = vin;
        this.combustible = combustible;
        this.transmision = transmision;
        this.propietario = propietario;
    }

    public void actualizarKilometraje(int km) {
        if (km > this.kilometraje) {
            this.kilometraje = km;
        }
    }

    @Override
    public String getClave() { return placa; }

    public String getPlaca() { return placa; }
    public Modelo getModelo() { return modelo; }
    public int getAnio() { return anio; }
    public String getColor() { return color; }
    public int getKilometraje() { return kilometraje; }
    public String getVin() { return vin; }
    public TipoCombustible getCombustible() { return combustible; }
    public Transmision getTransmision() { return transmision; }
    public Cliente getPropietario() { return propietario; }

    public void setModelo(Modelo modelo) { this.modelo = modelo; }
    public void setAnio(int anio) { this.anio = anio; }
    public void setColor(String color) { this.color = color; }
    public void setKilometraje(int kilometraje) { this.kilometraje = kilometraje; }
    public void setVin(String vin) { this.vin = vin; }
    public void setCombustible(TipoCombustible combustible) { this.combustible = combustible; }
    public void setTransmision(Transmision transmision) { this.transmision = transmision; }
    public void setPropietario(Cliente propietario) { this.propietario = propietario; }

    public String getDescripcion() {
        return placa + " - " + modelo.getNombreCompleto() + " " + anio + " " + color;
    }

    @Override
    public String toString() { return getDescripcion(); }
}
