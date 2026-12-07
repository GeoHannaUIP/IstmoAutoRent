package com.istmo.autorrent.view;

import com.istmo.autorrent.model.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

public final class OrdenTrabajoView extends JPanel {
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm");
    private final CardLayout cards = new CardLayout();
    private final JTextField filtroPlaca = new JTextField(12);
    private final JComboBox<String> filtroEstado = new JComboBox<>(
            new String[]{"Todos", "abierta", "diagnostico", "en_proceso", "finalizada", "cancelada"});
    private final JTextField filtroFecha = new JTextField(12);
    private final JButton buscar = new JButton("Buscar");
    private final JButton actualizar = new JButton("Actualizar");
    private final JButton detalle = new JButton("Ver detalle");
    private final JButton volverDetalle = new JButton("Volver a órdenes");
    private final JButton volverFormulario = new JButton("Volver a órdenes");
    private final DefaultTableModel ordenModel = new DefaultTableModel(
            new String[]{"N.º", "Placa", "Vehículo", "Responsable", "Apertura", "Estado", "Mano de obra"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable ordenTable = new JTable(ordenModel);
    private final DefaultTableModel detalleModel = new DefaultTableModel(
            new String[]{"Servicio", "Cantidad", "Costo unitario", "Total"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable detalleTable = new JTable(detalleModel);
    private final JLabel total = new JLabel("Total de servicios registrados: 0.00");
    private final JLabel ordenTitulo = new JLabel("Ficha de la orden");
    private final JComboBox<VehiculoOpcion> vehiculo = new JComboBox<>();
    private final JTextArea problemaNuevo = new JTextArea(3, 28);
    private final JTextArea diagnosticoNuevo = new JTextArea(3, 28);
    private final JTextArea problemaDetalle = new JTextArea(3, 28);
    private final JTextArea diagnosticoDetalle = new JTextArea(3, 28);
    private final JComboBox<ServicioTaller> servicio = new JComboBox<>();
    private final JTextField cantidad = new JTextField("1.00", 8);
    private final JTextField costo = new JTextField("0.00", 10);
    private final JButton abrir = new JButton("Abrir orden");
    private final JButton nueva = new JButton("Nueva orden");
    private final JButton guardarDiagnostico = new JButton("Guardar diagnóstico");
    private final JButton avanzar = new JButton("Avanzar estado");
    private final JButton cancelar = new JButton("Cancelar orden");
    private final JButton agregar = new JButton("Agregar servicio");
    private final JButton refrescarVehiculos = new JButton("Actualizar vehículos");
    private final JButton refrescarServicios = new JButton("Actualizar servicios");
    private List<OrdenTrabajo> ordenes = List.of();
    private boolean creando;

    public OrdenTrabajoView() {
        setLayout(cards);
        setBackground(UiTheme.BACKGROUND);
        for (JButton button : new JButton[]{buscar, actualizar, detalle, volverDetalle, volverFormulario,
                guardarDiagnostico, avanzar, cancelar, refrescarVehiculos, refrescarServicios}) UiTheme.secondary(button);
        for (JButton button : new JButton[]{nueva, abrir, agregar}) UiTheme.primary(button);
        for (JTextField field : new JTextField[]{filtroPlaca, filtroFecha, cantidad, costo}) UiTheme.input(field);
        for (JTextArea area : new JTextArea[]{problemaNuevo, diagnosticoNuevo, problemaDetalle, diagnosticoDetalle}) {
            UiTheme.input(area);
            area.setLineWrap(true);
            area.setWrapStyleWord(true);
        }
        problemaDetalle.setEditable(false);
        for (JComboBox<?> combo : new JComboBox<?>[]{filtroEstado, vehiculo, servicio}) UiTheme.combo(combo);
        filtroEstado.setPreferredSize(new Dimension(170, UiTheme.CONTROL_HEIGHT));
        filtroEstado.setRenderer((list, value, index, selected, focus) -> {
            JLabel label = new JLabel("Todos".equals(value) ? "Todos los estados" : etiqueta(value));
            label.setOpaque(true);
            label.setBackground(selected ? UiTheme.ACCENT_LIGHT : UiTheme.SURFACE);
            label.setForeground(UiTheme.TEXT);
            label.setBorder(BorderFactory.createEmptyBorder(4, 9, 4, 9));
            return label;
        });
        UiTheme.table(ordenTable, 0, 6);
        ordenTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        ordenTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        int[] widths = {62, 100, 165, 165, 160, 118, 130};
        for (int index = 0; index < widths.length; index++)
            ordenTable.getColumnModel().getColumn(index).setPreferredWidth(widths[index]);
        ordenTable.getColumnModel().getColumn(5).setCellRenderer(UiTheme.statusRenderer());
        UiTheme.table(detalleTable, 1, 2, 3);
        ordenTable.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) detalle.setEnabled(selectedOrden() != null);
        });
        detalle.setEnabled(false);
        add(buildList(), "lista");
        add(buildDetail(), "detalle");
        add(buildForm(), "formulario");
        cards.show(this, "lista");
        nuevaOrden();
    }

    private JPanel buildList() {
        JPanel page = page();
        JPanel filters = new JPanel(new GridBagLayout());
        filters.setBackground(UiTheme.SURFACE);
        filters.setBorder(UiTheme.cardBorder());
        GridBagConstraints cell = new GridBagConstraints();
        cell.gridy = 0;
        cell.fill = GridBagConstraints.HORIZONTAL;
        cell.anchor = GridBagConstraints.SOUTH;
        cell.insets = new Insets(0, 0, 0, 10);
        cell.gridx = 0; cell.weightx = 2;
        filters.add(UiTheme.fieldGroup("Placa", filtroPlaca), cell);
        cell.gridx = 1; cell.weightx = 1;
        filters.add(UiTheme.fieldGroup("Estado", filtroEstado), cell);
        cell.gridx = 2; cell.weightx = 1;
        filters.add(UiTheme.fieldGroup("Apertura (AAAA-MM-DD)", filtroFecha), cell);
        cell.gridx = 3; cell.weightx = 0;
        filters.add(buscar, cell);
        cell.gridx = 4; cell.insets = new Insets(0, 0, 0, 0);
        filters.add(actualizar, cell);
        page.add(filters, BorderLayout.NORTH);
        JPanel card = card();
        JScrollPane scroll = new JScrollPane(ordenTable);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        card.add(scroll, BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        actions.setOpaque(false);
        actions.add(detalle);
        card.add(actions, BorderLayout.SOUTH);
        page.add(card, BorderLayout.CENTER);
        return page;
    }

    private JPanel buildDetail() {
        JPanel page = page();
        page.add(heading(ordenTitulo, volverDetalle), BorderLayout.NORTH);
        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(UiTheme.BACKGROUND);
        JPanel information = card();
        JPanel fields = new JPanel(new GridLayout(0, 2, 14, 14));
        fields.setOpaque(false);
        fields.add(UiTheme.fieldGroup("Problema", new JScrollPane(problemaDetalle)));
        fields.add(UiTheme.fieldGroup("Diagnóstico", new JScrollPane(diagnosticoDetalle)));
        information.add(fields, BorderLayout.CENTER);
        JPanel manage = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        manage.setOpaque(false);
        manage.add(guardarDiagnostico);
        manage.add(avanzar);
        manage.add(cancelar);
        information.add(manage, BorderLayout.SOUTH);
        information.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(information);
        content.add(Box.createVerticalStrut(16));
        JPanel services = card();
        JLabel heading = new JLabel("Servicios y mano de obra");
        heading.setFont(UiTheme.font(16, true));
        services.add(heading, BorderLayout.NORTH);
        JPanel center = new JPanel(new BorderLayout(0, 12));
        center.setOpaque(false);
        JScrollPane detailsScroll = new JScrollPane(detalleTable);
        detailsScroll.setPreferredSize(new Dimension(0, 170));
        center.add(detailsScroll, BorderLayout.CENTER);
        JPanel addFields = new JPanel(new GridLayout(0, 3, 10, 0));
        addFields.setOpaque(false);
        addFields.add(UiTheme.fieldGroup("Servicio", servicio));
        addFields.add(UiTheme.fieldGroup("Cantidad", cantidad));
        addFields.add(UiTheme.fieldGroup("Costo unitario", costo));
        center.add(addFields, BorderLayout.SOUTH);
        services.add(center, BorderLayout.CENTER);
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.add(total, BorderLayout.WEST);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(refrescarServicios);
        buttons.add(agregar);
        footer.add(buttons, BorderLayout.EAST);
        services.add(footer, BorderLayout.SOUTH);
        services.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(services);
        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(UiTheme.BACKGROUND);
        page.add(scroll, BorderLayout.CENTER);
        return page;
    }

    private JPanel buildForm() {
        JPanel page = page();
        page.add(heading(new JLabel("Nueva orden de trabajo"), volverFormulario), BorderLayout.NORTH);
        JPanel form = card();
        JPanel fields = new JPanel(new GridLayout(0, 1, 0, 14));
        fields.setOpaque(false);
        fields.add(UiTheme.fieldGroup("Vehículo disponible *", vehiculo));
        fields.add(UiTheme.fieldGroup("Descripción del problema *", new JScrollPane(problemaNuevo)));
        fields.add(UiTheme.fieldGroup("Diagnóstico (opcional)", new JScrollPane(diagnosticoNuevo)));
        form.add(fields, BorderLayout.NORTH);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(refrescarVehiculos);
        actions.add(abrir);
        form.add(actions, BorderLayout.SOUTH);
        JPanel width = new JPanel(new BorderLayout());
        width.setOpaque(false);
        width.add(form, BorderLayout.WEST);
        JScrollPane scroll = new JScrollPane(width);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(UiTheme.BACKGROUND);
        page.add(scroll, BorderLayout.CENTER);
        return page;
    }

    private JPanel page() {
        JPanel panel = new JPanel(new BorderLayout(0, UiTheme.SPACE));
        panel.setBackground(UiTheme.BACKGROUND);
        panel.setBorder(BorderFactory.createEmptyBorder(18, 22, 22, 22));
        return panel;
    }

    private JPanel card() {
        JPanel panel = new JPanel(new BorderLayout(0, 14));
        panel.setBackground(UiTheme.SURFACE);
        panel.setBorder(UiTheme.cardBorder());
        return panel;
    }

    private JPanel heading(JLabel title, JButton back) {
        title.setFont(UiTheme.font(20, true));
        title.setForeground(UiTheme.TEXT);
        JPanel panel = new JPanel(new BorderLayout());
        panel.setOpaque(false);
        panel.add(title, BorderLayout.WEST);
        panel.add(back, BorderLayout.EAST);
        return panel;
    }

    public void setOrdenes(List<OrdenTrabajo> items) {
        ordenTable.clearSelection();
        ordenes = List.copyOf(items);
        ordenModel.setRowCount(0);
        for (OrdenTrabajo item : items) ordenModel.addRow(new Object[]{item.id(), item.placa(), item.vehiculo(),
                item.responsable(), FECHA.format(item.apertura()), etiqueta(item.estado()), importe(item.total())});
        detalle.setEnabled(false);
    }

    public void setDetalles(int idOrden, List<DetalleOrdenTrabajo> items) {
        OrdenTrabajo selected = selectedOrden();
        if (selected == null || selected.id() != idOrden) return;
        detalleModel.setRowCount(0);
        BigDecimal suma = BigDecimal.ZERO;
        for (DetalleOrdenTrabajo item : items) {
            BigDecimal subtotal = item.total();
            suma = suma.add(subtotal);
            detalleModel.addRow(new Object[]{item.servicio(), item.cantidad(), importe(item.costoUnitario()),
                    importe(subtotal)});
        }
        total.setText("Total de servicios registrados: " + importe(suma));
        for (int index = 0; index < ordenes.size(); index++) {
            if (ordenes.get(index).id() == idOrden) {
                ordenModel.setValueAt(importe(suma), index, 6);
                break;
            }
        }
    }

    private String importe(BigDecimal valor) {
        return valor.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    public void setVehiculos(List<VehiculoOpcion> items) {
        vehiculo.removeAllItems();
        for (VehiculoOpcion item : items) vehiculo.addItem(item);
    }

    public void setServicios(List<ServicioTaller> items) {
        servicio.removeAllItems();
        for (ServicioTaller item : items) servicio.addItem(item);
    }

    public OrdenTrabajo selectedOrden() {
        int index = ordenTable.getSelectedRow();
        return index < 0 ? null : ordenes.get(ordenTable.convertRowIndexToModel(index));
    }

    public void showDetail() {
        OrdenTrabajo selected = selectedOrden();
        if (selected == null) return;
        creando = false;
        ordenTitulo.setText("Orden n.º " + selected.id() + " · " + selected.placa());
        problemaDetalle.setText(selected.problema());
        diagnosticoDetalle.setText(selected.diagnostico() == null ? "" : selected.diagnostico());
        boolean editable = !"finalizada".equals(selected.estado()) && !"cancelada".equals(selected.estado());
        diagnosticoDetalle.setEditable(editable);
        guardarDiagnostico.setVisible(editable);
        avanzar.setVisible(editable);
        cancelar.setVisible(editable);
        agregar.setVisible(editable);
        cards.show(this, "detalle");
    }

    public void startNew() {
        nuevaOrden();
        cards.show(this, "formulario");
        vehiculo.requestFocusInWindow();
    }

    public void showList() { cards.show(this, "lista"); }

    public VehiculoOpcion selectedVehiculo() { return (VehiculoOpcion) vehiculo.getSelectedItem(); }
    public ServicioTaller selectedServicio() { return (ServicioTaller) servicio.getSelectedItem(); }
    public String problema() { return problemaNuevo.getText(); }
    public String diagnostico() { return creando ? diagnosticoNuevo.getText() : diagnosticoDetalle.getText(); }
    public BigDecimal cantidad() { return new BigDecimal(cantidad.getText().trim()); }
    public BigDecimal costo() { return new BigDecimal(costo.getText().trim()); }
    public String filtroPlaca() { return filtroPlaca.getText(); }
    public String filtroEstado() { return filtroEstado.getSelectedIndex() == 0 ? "" : (String) filtroEstado.getSelectedItem(); }
    public LocalDate filtroFecha() { return filtroFecha.getText().isBlank() ? null : LocalDate.parse(filtroFecha.getText().trim()); }

    public void nuevaOrden() {
        creando = true;
        ordenTable.clearSelection();
        problemaNuevo.setText("");
        diagnosticoNuevo.setText("");
        detalleModel.setRowCount(0);
        total.setText("Total de servicios registrados: 0.00");
    }

    public void onSelectionChange(Runnable action) {
        ordenTable.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) action.run();
        });
    }

    private String etiqueta(String estado) {
        return switch (estado) {
            case "abierta" -> "Abierta";
            case "diagnostico" -> "Diagnóstico";
            case "en_proceso" -> "En proceso";
            case "finalizada" -> "Finalizada";
            default -> "Cancelada";
        };
    }

    public JButton buscarButton() { return buscar; }
    public JButton actualizarButton() { return actualizar; }
    public JButton detalleButton() { return detalle; }
    public JButton volverDetalleButton() { return volverDetalle; }
    public JButton volverFormularioButton() { return volverFormulario; }
    public JButton abrirButton() { return abrir; }
    public JButton nuevaButton() { return nueva; }
    public JButton guardarDiagnosticoButton() { return guardarDiagnostico; }
    public JButton avanzarButton() { return avanzar; }
    public JButton cancelarButton() { return cancelar; }
    public JButton agregarButton() { return agregar; }
    public JButton refrescarVehiculosButton() { return refrescarVehiculos; }
    public JButton refrescarServiciosButton() { return refrescarServicios; }
}
