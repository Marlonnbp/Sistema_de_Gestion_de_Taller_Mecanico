package vista;

import gestores.Taller;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import modelo.*;

class PanelOrdenes extends PanelBase {

    private static final String TODOS = "TODOS LOS ACTIVOS";

    private final JTextField txtBuscar = new JTextField(16);
    private final JComboBox<Object> cmbEstado = new JComboBox<>();
    private final DefaultTableModel modeloOrdenes = Interfaz.modelo("Código", "Ingreso", "Cliente", "Placa",
            "Modelo", "Mecánico", "Entrega est.", "Estado", "Total (S/)");
    private final JTable tablaOrdenes = Interfaz.tabla(modeloOrdenes);
    private final DefaultTableModel modeloItems = Interfaz.modelo("Código", "Descripción", "Tipo", "Cantidad",
            "P. unitario", "Subtotal");
    private final JTable tablaItems = new JTable(modeloItems);
    private final JLabel lblResumen = new JLabel(" ");

    PanelOrdenes(ContextoApp contexto) {
        super(contexto);
        boolean recepcion = contexto.puede(Permiso.RECEPCION);
        boolean tecnico = contexto.puede(Permiso.TRABAJO_TECNICO);

        cmbEstado.addItem(TODOS);
        for (EstadoOrden e : EstadoOrden.values()) {
            cmbEstado.addItem(e);
        }
        JPanel cabecera = new JPanel(new BorderLayout());
        JPanel izquierda = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        if (recepcion) {
            izquierda.add(Interfaz.boton("Nueva orden", Interfaz.VERDE, this::nuevaOrden));
        }
        JPanel busqueda = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        busqueda.add(new JLabel("Estado:"));
        busqueda.add(cmbEstado);
        busqueda.add(new JLabel("Código / cliente / placa:"));
        busqueda.add(txtBuscar);
        busqueda.add(Interfaz.boton("Buscar", null, this::refrescar));
        cabecera.add(izquierda, BorderLayout.WEST);
        cabecera.add(busqueda, BorderLayout.EAST);
        cmbEstado.addActionListener(e -> refrescar());
        txtBuscar.addActionListener(e -> refrescar());
        add(cabecera, BorderLayout.NORTH);

        tablaItems.setRowHeight(22);
        tablaItems.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tablaOrdenes.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                mostrarDetalle();
            }
        });

        JPanel acciones = new JPanel(new GridLayout(0, 4, 6, 6));
        acciones.add(Interfaz.boton("Ver ficha", null, () -> conOrden(o ->
                Interfaz.mostrarTexto(this, o.getCodigo(), Reportes.orden(o)))));
        if (recepcion) {
            acciones.add(Interfaz.boton("Asignar mecánico", Interfaz.AZUL, () -> conOrden(this::asignarMecanico)));
        } else if (tecnico) {
            acciones.add(Interfaz.boton("Tomar orden", Interfaz.AZUL, () -> conOrden(o -> modificar(() ->
                    taller().asignarMecanico(contexto.getUsuario(), o, contexto.getUsuario())))));
        }
        if (tecnico) {
            acciones.add(Interfaz.boton("Diagnóstico", Interfaz.CELESTE, () -> conOrden(this::diagnosticar)));
            acciones.add(Interfaz.boton("Agregar ítem", Interfaz.CELESTE, () -> conOrden(this::agregarItem)));
            acciones.add(Interfaz.boton("Quitar ítem", null, () -> conOrden(this::quitarItem)));
        }
        acciones.add(Interfaz.boton("Cambiar estado", Interfaz.AZUL, () -> conOrden(this::cambiarEstado)));
        if (recepcion) {
            acciones.add(Interfaz.boton("Anular orden", Interfaz.ROJO, () -> conOrden(this::anular)));
        }

        JPanel inferior = new JPanel(new BorderLayout(6, 6));
        JScrollPane scrollItems = new JScrollPane(tablaItems);
        scrollItems.setBorder(BorderFactory.createTitledBorder("Cotización de la orden seleccionada"));
        inferior.add(scrollItems, BorderLayout.CENTER);
        JPanel pie = new JPanel(new BorderLayout(6, 6));
        pie.add(lblResumen, BorderLayout.NORTH);
        pie.add(acciones, BorderLayout.CENTER);
        inferior.add(pie, BorderLayout.SOUTH);

        JSplitPane division = new JSplitPane(JSplitPane.VERTICAL_SPLIT, new JScrollPane(tablaOrdenes), inferior);
        division.setResizeWeight(0.5);
        add(division, BorderLayout.CENTER);
        refrescar();
    }

    private Taller taller() {
        return contexto.getTaller();
    }

    @Override
    void refrescar() {
        String seleccion = Interfaz.claveSeleccionada(tablaOrdenes);
        modeloOrdenes.setRowCount(0);
        Usuario actual = contexto.getUsuario();
        Object filtro = cmbEstado.getSelectedItem();
        for (OrdenTrabajo o : taller().getOrdenes().buscar(txtBuscar.getText().trim())) {
            boolean coincide = TODOS.equals(filtro) ? o.estaActiva() : o.getEstado() == filtro;
            // El mecánico ve sus órdenes y las que aún no tienen responsable
            boolean visible = actual.getRol() != RolUsuario.MECANICO || o.getMecanico() == actual
                    || (o.getMecanico() == null && o.estaActiva());
            if (coincide && visible) {
                modeloOrdenes.addRow(new Object[]{o.getCodigo(), Interfaz.fecha(o.getFechaIngreso()),
                    o.getCliente().getNombres(), o.getVehiculo().getPlaca(),
                    o.getVehiculo().getModelo().getNombreCompleto(),
                    o.getMecanico() == null ? "-" : o.getMecanico().getNombreCompleto(),
                    o.getFechaEntregaEstimada().isEmpty() ? "-" : o.getFechaEntregaEstimada(),
                    o.getEstado(), Interfaz.soles(o.calcularTotal())});
            }
        }
        // Mantener seleccionada la orden con la que se está trabajando
        for (int i = 0; seleccion != null && i < tablaOrdenes.getRowCount(); i++) {
            if (tablaOrdenes.getValueAt(i, 0).equals(seleccion)) {
                tablaOrdenes.setRowSelectionInterval(i, i);
            }
        }
        mostrarDetalle();
    }

    private OrdenTrabajo seleccionada() {
        return taller().getOrdenes().leerCualquiera(Interfaz.claveSeleccionada(tablaOrdenes));
    }

    private void mostrarDetalle() {
        modeloItems.setRowCount(0);
        OrdenTrabajo o = seleccionada();
        if (o == null) {
            lblResumen.setText("Seleccione una orden.");
            return;
        }
        for (int i = 0; i < o.getCantidadItems(); i++) {
            ItemCotizacion it = o.getItem(i);
            modeloItems.addRow(new Object[]{it.getReferencia().getCodigo(), it.getDescripcion(),
                it.getReferencia().getTipo(), it.getCantidad(), Interfaz.soles(it.getPrecioUnitario()),
                Interfaz.soles(it.calcularSubtotal())});
        }
        lblResumen.setText(String.format("%s  |  Subtotal: S/ %.2f   IGV: S/ %.2f   Total: S/ %.2f",
                o.getCodigo(), o.calcularSubtotal(), o.calcularIGV(), o.calcularTotal()));
    }

    private void conOrden(java.util.function.Consumer<OrdenTrabajo> accion) {
        OrdenTrabajo o = seleccionada();
        if (o == null) {
            Interfaz.informar(this, "Seleccione una orden de la lista.");
            return;
        }
        accion.accept(o);
    }

    private void modificar(Runnable operacion) {
        OrdenTrabajo o = seleccionada();
        ejecutar(o == null ? "Operación sobre órdenes" : "Modificación de la orden " + o.getCodigo(), operacion);
        refrescar();
    }

    /** Si el repuesto cotizado no alcanza en stock, sugiere equivalentes (búsqueda en anchura sobre el grafo). */
    private void avisarAlternativas(OrdenTrabajo o, ItemCatalogo item, int cantidad) {
        if (!(item instanceof Repuesto r) || r.hayStock(cantidad)) {
            return;
        }
        Repuesto[] alternativas = taller().getCatalogo().buscarAlternativas(r, cantidad, o.getVehiculo().getModelo());
        StringBuilder sb = new StringBuilder("Stock insuficiente de " + r.getNombre() + " (hay " + r.getStock()
                + ", se piden " + cantidad + ").\n");
        if (alternativas.length == 0) {
            sb.append("No hay repuestos alternativos con stock disponible.");
        } else {
            sb.append("Alternativos disponibles (más cercanos primero):\n");
            for (Repuesto a : alternativas) {
                sb.append("  ").append(a).append("\n");
            }
        }
        Interfaz.informar(this, sb.toString());
    }

    private void nuevaOrden() {
        Vehiculo[] vehiculos = taller().getVehiculos().filtrar(v -> v.isActivo()
                && !taller().getOrdenes().tieneOrdenActiva(v));
        if (vehiculos.length == 0) {
            Interfaz.informar(this, "No hay vehículos disponibles. Registre uno o cierre su orden activa.");
            return;
        }
        JComboBox<Vehiculo> cmbVehiculo = new JComboBox<>(vehiculos);
        JLabel lblDueno = new JLabel();
        JTextField km = new JTextField();
        JComboBox<NivelCombustible> nivel = new JComboBox<>(NivelCombustible.values());
        JTextField motivo = new JTextField();
        JTextField observaciones = new JTextField();
        JTextField entrega = new JTextField();
        Runnable alElegir = () -> {
            Vehiculo v = (Vehiculo) cmbVehiculo.getSelectedItem();
            lblDueno.setText(v.getPropietario().toString());
            km.setText(String.valueOf(v.getKilometraje()));
        };
        cmbVehiculo.addActionListener(e -> alElegir.run());
        alElegir.run();
        JPanel formulario = Interfaz.formulario(new String[]{"Vehículo:", "Cliente:", "Km de ingreso:",
            "Nivel combustible:", "Motivo / falla:", "Observaciones:", "Entrega (dd/mm/aaaa):"},
                new JComponent[]{cmbVehiculo, lblDueno, km, nivel, motivo, observaciones, entrega});
        // Si hay un error de validación, el formulario se vuelve a mostrar con lo escrito
        while (Interfaz.aceptar(this, formulario, "Nueva orden de trabajo")) {
            if (ejecutar("Nueva orden de trabajo", () -> taller().abrirOrden(contexto.getUsuario(), (Vehiculo) cmbVehiculo.getSelectedItem(),
                    motivo.getText(), km.getText(), (NivelCombustible) nivel.getSelectedItem(),
                    observaciones.getText(), entrega.getText()))) {
                break;
            }
        }
        refrescar();
    }

    private void asignarMecanico(OrdenTrabajo o) {
        Usuario[] mecanicos = taller().getUsuarios().filtrar(u -> u.isActivo() && u.getRol() == RolUsuario.MECANICO);
        if (mecanicos.length == 0) {
            Interfaz.informar(this, "No hay mecánicos activos. El administrador debe crear uno en Usuarios.");
            return;
        }
        JComboBox<Usuario> combo = new JComboBox<>(mecanicos);
        if (o.getMecanico() != null) {
            combo.setSelectedItem(o.getMecanico());
        }
        if (Interfaz.aceptar(this, combo, "Mecánico para " + o.getCodigo())) {
            modificar(() -> taller().asignarMecanico(contexto.getUsuario(), o, (Usuario) combo.getSelectedItem()));
        }
    }

    private void diagnosticar(OrdenTrabajo o) {
        JTextArea area = new JTextArea(o.getDiagnostico() == null ? "" : o.getDiagnostico().consultar(), 6, 45);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        if (Interfaz.aceptar(this, new JScrollPane(area), "Diagnóstico de " + o.getCodigo())) {
            modificar(() -> {
                taller().exigirTrabajoTecnico(contexto.getUsuario(), o);
                o.registrarDiagnostico(util.Validador.requerido(area.getText(), "Diagnóstico"));
            });
        }
    }

    private void agregarItem(OrdenTrabajo o) {
        ItemCatalogo[] disponibles = taller().getCatalogo().listarCompatibles(o.getVehiculo().getModelo());
        if (disponibles.length == 0) {
            Interfaz.informar(this, "No hay ítems compatibles en el catálogo.");
            return;
        }
        JComboBox<ItemCatalogo> combo = new JComboBox<>(disponibles);
        JSpinner cantidad = new JSpinner(new SpinnerNumberModel(1, 1, 1000, 1));
        JPanel formulario = Interfaz.formulario(new String[]{"Ítem:", "Cantidad:"}, new JComponent[]{combo, cantidad});
        combo.setPreferredSize(new java.awt.Dimension(430, combo.getPreferredSize().height));
        if (Interfaz.aceptar(this, formulario, "Cotizar - " + o.getCodigo())) {
            modificar(() -> {
                taller().exigirTrabajoTecnico(contexto.getUsuario(), o);
                o.agregarItem((ItemCatalogo) combo.getSelectedItem(), (Integer) cantidad.getValue());
                avisarAlternativas(o, (ItemCatalogo) combo.getSelectedItem(), (Integer) cantidad.getValue());
            });
        }
    }

    private void quitarItem(OrdenTrabajo o) {
        int fila = tablaItems.getSelectedRow();
        modificar(() -> {
            taller().exigirTrabajoTecnico(contexto.getUsuario(), o);
            o.quitarItem(fila);
        });
    }

    private void cambiarEstado(OrdenTrabajo o) {
        JComboBox<EstadoOrden> combo = new JComboBox<>();
        for (EstadoOrden e : EstadoOrden.values()) {
            boolean soloRecepcion = e == EstadoOrden.APROBADA || e == EstadoOrden.FACTURADA;
            if (e != EstadoOrden.ANULADA && o.getEstado().puedePasarA(e)
                    && (!soloRecepcion || contexto.puede(Permiso.RECEPCION))) {
                combo.addItem(e);
            }
        }
        if (combo.getItemCount() == 0) {
            Interfaz.informar(this, "No hay cambios de estado disponibles para su rol.");
            return;
        }
        if (Interfaz.aceptar(this, combo, o.getCodigo() + " está " + o.getEstado() + ". Nuevo estado:")) {
            modificar(() -> taller().cambiarEstado(contexto.getUsuario(), o, (EstadoOrden) combo.getSelectedItem()));
        }
    }

    private void anular(OrdenTrabajo o) {
        if (Interfaz.confirmar(this, "¿Anular la orden " + o.getCodigo() + "? Si estaba aprobada, "
                + "los repuestos vuelven al almacén.")) {
            modificar(() -> taller().cambiarEstado(contexto.getUsuario(), o, EstadoOrden.ANULADA));
        }
    }
}
