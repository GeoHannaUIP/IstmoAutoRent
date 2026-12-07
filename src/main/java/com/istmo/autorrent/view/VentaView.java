package com.istmo.autorrent.view;

import com.istmo.autorrent.model.ClienteOpcion;
import com.istmo.autorrent.model.VehiculoOpcion;
import com.istmo.autorrent.model.Venta;
import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class VentaView extends JPanel {
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm");
    private final JTextField filtro = new JTextField(22);
    private final JTextField desde = new JTextField(11);
    private final JTextField hasta = new JTextField(11);
    private final JButton buscar = new JButton("Buscar");
    private final JButton actualizar = new JButton("Actualizar historial");
    private final JButton nuevo = new JButton("Registrar venta");
    private final JButton verDetalle = new JButton("Ver detalle");
    private final JButton volverDetalle = new JButton("Volver a ventas");
    private final JButton volverFormulario = new JButton("Volver a ventas");
    private final JComboBox<ClienteOpcion> cliente = new JComboBox<>();
    private final JComboBox<VehiculoOpcion> vehiculo = new JComboBox<>();
    private final JTextField precio = new JTextField(16);
    private final JButton actualizarVehiculos = new JButton("Actualizar disponibles");
    private final JButton registrar = new JButton("Confirmar venta");
    private final VentaTableModel model = new VentaTableModel();
    private final JTable table = new JTable(model);
    private final JPanel cards = new JPanel(new CardLayout());
    private final JLabel[] detailValues = new JLabel[11];

    public VentaView() {
        setLayout(new BorderLayout());
        setBackground(UiTheme.BACKGROUND);
        styleControls();
        desde.setToolTipText("AAAA-MM-DD");
        hasta.setToolTipText("AAAA-MM-DD");
        cards.add(buildList(), "lista");
        cards.add(buildDetail(), "detalle");
        cards.add(buildForm(), "formulario");
        add(cards, BorderLayout.CENTER);
        table.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) verDetalle.setEnabled(selectedVenta() != null);
        });
        verDetalle.setEnabled(false);
        volverDetalle.addActionListener(event -> showList());
        volverFormulario.addActionListener(event -> showList());
        cliente.addActionListener(event -> actualizarBoton());
        vehiculo.addActionListener(event -> actualizarBoton());
        actualizarBoton();
    }

    private void styleControls() {
        for (JButton button : new JButton[]{actualizar, verDetalle, volverDetalle,
                volverFormulario, actualizarVehiculos}) UiTheme.secondary(button);
        for (JButton button : new JButton[]{nuevo, registrar}) UiTheme.primary(button);
        UiTheme.secondary(buscar);
        for (JTextField field : new JTextField[]{filtro, desde, hasta, precio}) UiTheme.input(field);
        for (JTextField field : new JTextField[]{filtro, desde, hasta}) {
            Dimension size = field.getPreferredSize();
            field.setPreferredSize(new Dimension(size.width, UiTheme.CONTROL_HEIGHT));
        }
        for (JComboBox<?> combo : new JComboBox<?>[]{cliente, vehiculo}) UiTheme.combo(combo);
    }

    private JPanel buildList() {
        JPanel list = page();
        JPanel filters = new JPanel(new GridBagLayout());
        filters.setBackground(UiTheme.SURFACE);
        filters.setBorder(UiTheme.cardBorder());
        GridBagConstraints cell = new GridBagConstraints();
        cell.gridy = 0;
        cell.fill = GridBagConstraints.HORIZONTAL;
        cell.anchor = GridBagConstraints.SOUTH;
        cell.insets = new Insets(0, 0, 0, 10);
        addFilter(filters, cell, 0, 2, "Placa o cliente", filtro);
        addFilter(filters, cell, 1, 1, "Desde (AAAA-MM-DD)", desde);
        addFilter(filters, cell, 2, 1, "Hasta (AAAA-MM-DD)", hasta);
        cell.gridx = 3; cell.weightx = 0;
        filters.add(buscar, cell);
        cell.gridx = 4; cell.insets = new Insets(0, 0, 0, 0);
        filters.add(actualizar, cell);
        list.add(filters, BorderLayout.NORTH);

        JPanel tableCard = new JPanel(new BorderLayout(0, 12));
        tableCard.setBackground(UiTheme.SURFACE);
        tableCard.setBorder(UiTheme.cardBorder());
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        TableRowSorter<VentaTableModel> sorter = new TableRowSorter<>(model);
        sorter.setComparator(0, Comparator.comparing(value -> LocalDateTime.parse((String) value, FECHA_HORA)));
        sorter.setComparator(3, Comparator.comparing(value -> new BigDecimal((String) value)));
        table.setRowSorter(sorter);
        UiTheme.table(table, 3);
        table.getColumnModel().getColumn(0).setPreferredWidth(180);
        table.getColumnModel().getColumn(1).setPreferredWidth(160);
        table.getColumnModel().getColumn(2).setPreferredWidth(280);
        table.getColumnModel().getColumn(3).setPreferredWidth(130);
        tableCard.add(new JScrollPane(table), BorderLayout.CENTER);
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        footer.setOpaque(false);
        footer.add(verDetalle);
        tableCard.add(footer, BorderLayout.SOUTH);
        list.add(tableCard, BorderLayout.CENTER);
        return list;
    }

    private void addFilter(JPanel filters, GridBagConstraints cell, int column, double weight,
                           String label, JComponent field) {
        JPanel group = new JPanel(new BorderLayout(0, 6));
        group.setOpaque(false);
        JLabel caption = new JLabel(label);
        caption.setFont(UiTheme.font(12, true));
        caption.setForeground(UiTheme.MUTED);
        group.add(caption, BorderLayout.NORTH);
        group.add(field, BorderLayout.CENTER);
        cell.gridx = column;
        cell.weightx = weight;
        filters.add(group, cell);
    }

    private JPanel buildDetail() {
        JPanel detail = page();
        detail.add(volverDetalle, BorderLayout.NORTH);
        JPanel card = new JPanel(new BorderLayout(0, 20));
        card.setBackground(UiTheme.SURFACE);
        card.setBorder(UiTheme.cardBorder());
        JLabel heading = new JLabel("Ficha de la venta");
        heading.setFont(UiTheme.font(20, true));
        card.add(heading, BorderLayout.NORTH);
        JPanel fields = new JPanel(new GridLayout(0, 2, 12, 14));
        fields.setOpaque(false);
        String[] labels = {"N.º de venta", "Fecha y hora", "Placa", "Marca", "Modelo",
                "Cliente", "Empleado", "Precio", "ID vehículo", "ID cliente", "ID empleado"};
        for (int index = 0; index < labels.length; index++) {
            detailValues[index] = new JLabel("—");
            fields.add(UiTheme.detailGroup(labels[index], detailValues[index]));
        }
        card.add(UiTheme.formScroll(fields), BorderLayout.CENTER);
        detail.add(card, BorderLayout.CENTER);
        return detail;
    }

    private JPanel buildForm() {
        JPanel formPage = page();
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JLabel heading = new JLabel("Registrar venta");
        heading.setFont(UiTheme.font(20, true));
        top.add(heading, BorderLayout.WEST);
        top.add(volverFormulario, BorderLayout.EAST);
        formPage.add(top, BorderLayout.NORTH);
        JPanel card = new JPanel(new BorderLayout(0, 20));
        card.setBackground(UiTheme.SURFACE);
        card.setBorder(UiTheme.cardBorder());
        JPanel fields = new JPanel(new GridLayout(0, 2, 12, 14));
        fields.setOpaque(false);
        addField(fields, "Cliente *", cliente);
        addField(fields, "Vehículo disponible *", vehiculo);
        addField(fields, "Precio de venta *", precio);
        card.add(fields, BorderLayout.NORTH);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(actualizarVehiculos);
        actions.add(registrar);
        card.add(actions, BorderLayout.SOUTH);
        formPage.add(card, BorderLayout.CENTER);
        return formPage;
    }

    private void addField(JPanel fields, String label, JComponent input) {
        fields.add(UiTheme.fieldGroup(label, input));
    }

    private JPanel page() {
        JPanel page = new JPanel(new BorderLayout(0, UiTheme.SPACE));
        page.setBackground(UiTheme.BACKGROUND);
        page.setBorder(BorderFactory.createEmptyBorder(18, 22, 22, 22));
        return page;
    }

    public void startNew() {
        cliente.setSelectedIndex(-1);
        vehiculo.setSelectedIndex(-1);
        precio.setText("");
        ((CardLayout) cards.getLayout()).show(cards, "formulario");
    }

    public void showList() {
        table.clearSelection();
        cliente.setSelectedIndex(-1);
        vehiculo.setSelectedIndex(-1);
        precio.setText("");
        ((CardLayout) cards.getLayout()).show(cards, "lista");
    }

    public void showDetail() {
        Venta selected = selectedVenta();
        if (selected == null) return;
        String[] values = {Integer.toString(selected.idVenta()), FECHA_HORA.format(selected.fechaVenta()),
                selected.placa(), selected.marca(), selected.modelo(), selected.nombreCliente(),
                selected.nombreEmpleado(), selected.precioVenta().toPlainString(),
                Integer.toString(selected.idVehiculo()), Integer.toString(selected.idCliente()),
                Integer.toString(selected.idEmpleado())};
        for (int index = 0; index < values.length; index++) {
            String value = values[index] == null || values[index].isBlank() ? "—" : values[index];
            detailValues[index].setText(value);
            detailValues[index].setToolTipText(value);
        }
        ((CardLayout) cards.getLayout()).show(cards, "detalle");
    }

    private Venta selectedVenta() {
        int row = table.getSelectedRow();
        return row < 0 ? null : model.getVenta(table.convertRowIndexToModel(row));
    }

    public void setClientes(List<ClienteOpcion> clientes) {
        cliente.removeAllItems();
        clientes.forEach(cliente::addItem);
        cliente.setSelectedIndex(-1);
        actualizarBoton();
    }

    public void setVehiculos(List<VehiculoOpcion> vehiculos) {
        VehiculoOpcion anterior = (VehiculoOpcion) vehiculo.getSelectedItem();
        vehiculo.removeAllItems();
        vehiculos.forEach(vehiculo::addItem);
        vehiculo.setSelectedIndex(-1);
        if (anterior != null) {
            for (int index = 0; index < vehiculo.getItemCount(); index++) {
                if (vehiculo.getItemAt(index).id() == anterior.id()) {
                    vehiculo.setSelectedIndex(index);
                    break;
                }
            }
        }
        actualizarBoton();
    }

    public void setVentas(List<Venta> ventas) {
        table.clearSelection();
        model.setVentas(ventas);
        verDetalle.setEnabled(false);
    }

    public ClienteOpcion selectedCliente() { return (ClienteOpcion) cliente.getSelectedItem(); }
    public VehiculoOpcion selectedVehiculo() { return (VehiculoOpcion) vehiculo.getSelectedItem(); }

    public BigDecimal readPrecio() {
        try { return new BigDecimal(precio.getText().trim()); }
        catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Ingresa un precio de venta válido.");
        }
    }

    public Filtros readFiltros() {
        return new Filtros(filtro.getText().trim(), parseFecha(desde.getText()), parseFecha(hasta.getText()));
    }

    private LocalDate parseFecha(String value) {
        if (value.isBlank()) return null;
        try { return LocalDate.parse(value.trim()); }
        catch (DateTimeParseException exception) {
            throw new IllegalArgumentException("Las fechas del filtro usan el formato AAAA-MM-DD.");
        }
    }

    public boolean confirmarRegistro(VehiculoOpcion seleccionado, ClienteOpcion comprador, BigDecimal monto) {
        String message = "¿Registrar la venta de " + seleccionado.placa() + " a " + comprador.nombre()
                + " por " + monto.toPlainString() + "?\nEsta operación conservará el historial y marcará el vehículo como Vendido.";
        return JOptionPane.showConfirmDialog(this, message, "Confirmar venta",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION;
    }

    public void limpiarPrecio() { precio.setText(""); }
    private void actualizarBoton() {
        registrar.setEnabled(cliente.getSelectedItem() != null && vehiculo.getSelectedItem() != null);
    }

    public JButton newButton() { return nuevo; }
    public JButton detailButton() { return verDetalle; }
    public JButton buscarButton() { return buscar; }
    public JButton actualizarButton() { return actualizar; }
    public JButton actualizarVehiculosButton() { return actualizarVehiculos; }
    public JButton registrarButton() { return registrar; }
    public JTextField filtroField() { return filtro; }

    public record Filtros(String texto, LocalDate desde, LocalDate hasta) { }

    private static final class VentaTableModel extends AbstractTableModel {
        private final String[] columns = {"Fecha", "Placa", "Cliente", "Precio"};
        private List<Venta> ventas = new ArrayList<>();

        public void setVentas(List<Venta> items) {
            ventas = new ArrayList<>(items);
            fireTableDataChanged();
        }
        public Venta getVenta(int row) { return ventas.get(row); }
        @Override public int getRowCount() { return ventas.size(); }
        @Override public int getColumnCount() { return columns.length; }
        @Override public String getColumnName(int column) { return columns[column]; }
        @Override public Object getValueAt(int row, int column) {
            Venta venta = ventas.get(row);
            return switch (column) {
                case 0 -> FECHA_HORA.format(venta.fechaVenta());
                case 1 -> venta.placa();
                case 2 -> venta.nombreCliente();
                case 3 -> venta.precioVenta().toPlainString();
                default -> "";
            };
        }
    }
}
