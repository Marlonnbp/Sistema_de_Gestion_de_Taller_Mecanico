package gestores;

import java.time.Year;
import modelo.Cliente;
import modelo.Modelo;
import modelo.TipoCombustible;
import modelo.Transmision;
import modelo.Vehiculo;
import util.ReglaNegocioException;
import util.Validador;

public class GestorVehiculos extends GestorEntidades<Vehiculo> {

    public static final int KM_MAXIMO = 2_000_000;

    public GestorVehiculos() {
        super(Vehiculo[]::new);
    }

    public Vehiculo crear(String placa, Modelo modelo, String anio, String color, String km, String vin,
            TipoCombustible combustible, Transmision transmision, Cliente propietario) {
        String id = Validador.placa(placa);
        exigirClaveLibre(id);
        exigirDatos(modelo, combustible, transmision, propietario);
        Vehiculo v = new Vehiculo(id, modelo, validarAnio(anio), Validador.requerido(color, "Color"),
                Validador.entero(km, "Kilometraje", 0, KM_MAXIMO), validarVin(vin, null),
                combustible, transmision, propietario);
        agregar(v);
        return v;
    }

    public void actualizar(String placa, Modelo modelo, String anio, String color, String km, String vin,
            TipoCombustible combustible, Transmision transmision, Cliente propietario, boolean permitirBajarKm) {
        Vehiculo v = obtener(placa);
        exigirDatos(modelo, combustible, transmision, propietario);
        int anioValido = validarAnio(anio);
        String colorValido = Validador.requerido(color, "Color");
        int kmValido = Validador.entero(km, "Kilometraje", 0, KM_MAXIMO);
        if (kmValido < v.getKilometraje() && !permitirBajarKm) {
            throw new ReglaNegocioException("El kilometraje no puede disminuir (actual: " + v.getKilometraje()
                    + "). Solo un administrador puede corregirlo.");
        }
        String vinValido = validarVin(vin, v);
        v.setModelo(modelo);
        v.setAnio(anioValido);
        v.setColor(colorValido);
        v.setKilometraje(kmValido);
        v.setVin(vinValido);
        v.setCombustible(combustible);
        v.setTransmision(transmision);
        v.setPropietario(propietario);
    }

    private void exigirDatos(Modelo modelo, TipoCombustible combustible, Transmision transmision, Cliente propietario) {
        if (modelo == null || !modelo.isActivo()) {
            throw new ReglaNegocioException("Seleccione una marca y un modelo activos.");
        }
        if (combustible == null || transmision == null) {
            throw new ReglaNegocioException("Seleccione combustible y transmisión.");
        }
        if (propietario == null || !propietario.isActivo()) {
            throw new ReglaNegocioException("Seleccione un propietario activo.");
        }
    }

    private int validarAnio(String anio) {
        return Validador.entero(anio, "Año", 1950, Year.now().getValue() + 1);
    }

    private String validarVin(String vin, Vehiculo propio) {
        String valor = Validador.vin(vin);
        if (!valor.isEmpty() && existe(v -> v != propio && v.getVin().equals(valor))) {
            throw new ReglaNegocioException("El VIN " + valor + " ya está registrado en otro vehículo.");
        }
        return valor;
    }

    public Vehiculo[] listarPorCliente(Cliente c) {
        return filtrar(v -> v.isActivo() && v.getPropietario() == c);
    }

    public Vehiculo[] buscar(String criterio, boolean incluirInactivos) {
        return filtrar(v -> (incluirInactivos || v.isActivo())
                && (contiene(v.getDescripcion(), criterio) || contiene(v.getPropietario().getDocumento(), criterio)
                || contiene(v.getPropietario().getNombres(), criterio) || contiene(v.getVin(), criterio)));
    }
}
