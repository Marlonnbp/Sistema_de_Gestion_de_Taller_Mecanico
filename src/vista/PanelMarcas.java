package vista;

import gestores.GestorMarcas;
import javax.swing.*;
import modelo.Marca;

class PanelMarcas extends PanelCrud {

    private final JTextField txtNombre = new JTextField();
    private final GestorMarcas gestor;

    PanelMarcas(ContextoApp contexto) {
        super(contexto, true);
        gestor = contexto.getTaller().getMarcas();
        construir(new String[]{"Marca:"}, new JComponent[]{txtNombre}, "Código", "Marca", "Modelos activos", "Estado");
    }

    @Override
    protected Object[][] filas(String criterio, boolean incluirInactivos) {
        Marca[] lista = gestor.buscar(criterio, incluirInactivos);
        Object[][] filas = new Object[lista.length][];
        for (int i = 0; i < lista.length; i++) {
            Marca m = lista[i];
            filas[i] = new Object[]{m.getCodigo(), m.getNombre(),
                contexto.getTaller().getModelos().listarPorMarca(m).length, m.getEstadoTexto()};
        }
        return filas;
    }

    @Override
    protected void mostrar(String clave) {
        txtNombre.setText(gestor.leerCualquiera(clave).getNombre());
    }

    @Override
    protected void limpiarCampos() {
        txtNombre.setText("");
    }

    @Override
    protected void registrar() {
        gestor.crear(txtNombre.getText());
    }

    @Override
    protected void actualizar(String clave) {
        gestor.actualizar(clave, txtNombre.getText());
    }

    @Override
    protected void darBaja(String clave) {
        contexto.getTaller().darBajaMarca(clave);
    }

    @Override
    protected void reactivar(String clave) {
        contexto.getTaller().reactivarMarca(clave);
    }
}
