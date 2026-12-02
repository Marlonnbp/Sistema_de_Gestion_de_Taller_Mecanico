package modelo;

import util.Codificador;

public class Repuesto extends ItemCatalogo {

    private int stock;
    private int stockMinimo;
    private double costo;
    private Proveedor proveedor;          // null = sin proveedor asignado
    private Modelo modeloCompatible;      // null = repuesto universal
    private Repuesto[] alternativos = new Repuesto[0]; // equivalentes que pueden reemplazarlo

    public Repuesto(String codigo, String nombre, double precio, int stock) {
        super(codigo, nombre, precio);
        setStock(stock);
    }

    public int getStock() { return stock; }
    public int getStockMinimo() { return stockMinimo; }
    public double getCosto() { return costo; }
    public Proveedor getProveedor() { return proveedor; }
    public Modelo getModeloCompatible() { return modeloCompatible; }

    public void setStock(int stock) {
        if (stock < 0) {
            throw new IllegalArgumentException("El stock no puede ser negativo.");
        }
        this.stock = stock;
    }

    public void setStockMinimo(int stockMinimo) { this.stockMinimo = stockMinimo; }
    public void setCosto(double costo) { this.costo = costo; }
    public void setProveedor(Proveedor proveedor) { this.proveedor = proveedor; }
    public void setModeloCompatible(Modelo modelo) { this.modeloCompatible = modelo; }

    public Repuesto[] getAlternativos() { return alternativos.clone(); }

    public boolean tieneAlternativo(Repuesto otro) {
        for (Repuesto r : alternativos) {
            if (r == otro) {
                return true;
            }
        }
        return false;
    }

    /** Solo agrega el enlace en este lado; Catalogo.vincular lo hace en ambos sentidos. */
    public void agregarAlternativo(Repuesto otro) {
        if (otro != this && !tieneAlternativo(otro)) {
            alternativos = java.util.Arrays.copyOf(alternativos, alternativos.length + 1);
            alternativos[alternativos.length - 1] = otro;
        }
    }

    public void quitarAlternativo(Repuesto otro) {
        for (int i = 0; i < alternativos.length; i++) {
            if (alternativos[i] == otro) {
                Repuesto[] nuevo = new Repuesto[alternativos.length - 1];
                System.arraycopy(alternativos, 0, nuevo, 0, i);
                System.arraycopy(alternativos, i + 1, nuevo, i, alternativos.length - i - 1);
                alternativos = nuevo;
                return;
            }
        }
    }

    public boolean esCompatible(Modelo modelo) {
        return modeloCompatible == null || modeloCompatible == modelo;
    }

    public boolean tieneStockBajo() {
        return stock <= stockMinimo;
    }

    public boolean hayStock(int cantidad) {
        return cantidad > 0 && stock >= cantidad;
    }

    public void descontarStock(int cantidad) {
        if (cantidad <= 0) {
            throw new IllegalArgumentException("La cantidad debe ser mayor que cero.");
        }
        if (cantidad > stock) {
            throw new IllegalArgumentException("Stock insuficiente de " + getNombre() + ".");
        }
        stock -= cantidad;
    }

    public void reponerStock(int cantidad) {
        if (cantidad <= 0) {
            throw new IllegalArgumentException("La cantidad debe ser mayor que cero.");
        }
        stock += cantidad;
    }

    @Override
    public String getTipo() {
        return "REPUESTO";
    }

    @Override
    public String toLinea() {
        return getTipo() + ";" + lineaBase() + ";" + stock + ";" + stockMinimo + ";" + costo + ";"
                + (proveedor == null ? "" : Codificador.codificar(proveedor.getRuc())) + ";"
                + (modeloCompatible == null ? "" : Codificador.codificar(modeloCompatible.getCodigo()));
    }

    @Override
    public String toString() {
        return super.toString() + " | Stock: " + stock;
    }
}
