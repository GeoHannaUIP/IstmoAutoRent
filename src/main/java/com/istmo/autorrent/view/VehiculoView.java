package com.istmo.autorrent.view;

import com.istmo.autorrent.model.*;
import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

public final class VehiculoView extends JPanel {
    private final JTextField search = new JTextField();
    private final JButton searchButton = new JButton("Buscar");
    private final JButton refreshButton = new JButton("Actualizar");
    private final JButton newButton = new JButton("Nuevo vehículo");
    private final JButton viewButton = new JButton("Ver detalle");
    private final JButton backDetail = new JButton("Volver a vehículos");
    private final JButton saveButton = new JButton("Guardar");
    private final JButton editButton = new JButton("Editar");
    private final JButton deleteButton = new JButton("Eliminar");
    private final JButton clearButton = new JButton("Volver a vehículos");
    private final JComboBox<Object> statusFilter = new JComboBox<>();
    private final JComboBox<Marca> brand = new JComboBox<>();
    private final JComboBox<ModeloVehiculo> model = new JComboBox<>();
    private final JTextField plate = new JTextField();
    private final JTextField vin = new JTextField();
    private final JTextField year = new JTextField();
    private final JTextField color = new JTextField();
    private final JTextField mileage = new JTextField();
    private final JTextField cost = new JTextField();
    private final JTextField acquisitionDate = new JTextField();
    private final JComboBox<EstadoVehiculo> status = new JComboBox<>(EstadoVehiculo.values());
    private final VehiculoTableModel tableModel = new VehiculoTableModel();
    private final JTable table = new JTable(tableModel);
    private final TableRowSorter<VehiculoTableModel> sorter = new TableRowSorter<>(tableModel);
    private final JLabel resultCount = new JLabel("0 vehículos");
    private final JLabel detailHeading = new JLabel("Ficha del vehículo");
    private final Map<JComponent, JLabel> errors = new IdentityHashMap<>();
    private final JPanel cards = new JPanel(new CardLayout());
    private final JLabel[] detailValues = new JLabel[10];
    private List<ModeloVehiculo> modelos = List.of();
    private final boolean canEdit;
    private JComponent firstInvalid;

    public VehiculoView(boolean canEdit) {
        setLayout(new BorderLayout());
        setBackground(UiTheme.BACKGROUND);
        this.canEdit = canEdit;
        styleControls();
        statusFilter.addItem("Todos los estados");
        for (EstadoVehiculo estado : EstadoVehiculo.values()) statusFilter.addItem(estado);
        cards.add(buildList(), "lista");
        cards.add(buildDetail(), "detalle");
        cards.add(buildForm(), "formulario");
        add(cards, BorderLayout.CENTER);
        brand.addActionListener(event -> filtrarModelos());
        statusFilter.addActionListener(event -> applyStatusFilter());
        sorter.addRowSorterListener(event -> updateCount());
        table.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) updateButtons(selectedVehiculo() != null);
        });
        backDetail.addActionListener(event -> showList());
        setFormEditable(false);
        updateButtons(false);
    }

    private void styleControls() {
        for (JButton button : new JButton[]{refreshButton, viewButton, editButton,
                deleteButton, clearButton, backDetail}) UiTheme.secondary(button);
        for (JButton button : new JButton[]{newButton, saveButton}) UiTheme.primary(button);
        UiTheme.secondary(searchButton);
        for (JTextField field : new JTextField[]{search, plate, vin, year, color, mileage,
                cost, acquisitionDate}) UiTheme.input(field);
        for (JComboBox<?> combo : new JComboBox<?>[]{statusFilter, brand, model, status}) UiTheme.combo(combo);
        statusFilter.setPreferredSize(new Dimension(175, UiTheme.CONTROL_HEIGHT));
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
        filterField(filters, cell, 0, 2, "Placa, VIN, marca o modelo", search);
        filterField(filters, cell, 1, 1, "Estado", statusFilter);
        cell.gridx = 2; cell.weightx = 0;
        filters.add(searchButton, cell);
        cell.gridx = 3; cell.insets = new Insets(0, 0, 0, 0);
        filters.add(refreshButton, cell);
        list.add(filters, BorderLayout.NORTH);

        JPanel tableArea = new JPanel(new BorderLayout(0, 12));
        tableArea.setBackground(UiTheme.SURFACE);
        tableArea.setBorder(UiTheme.cardBorder());
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowSorter(sorter);
        UiTheme.table(table, 2, 3);
        table.getColumnModel().getColumn(0).setPreferredWidth(150);
        table.getColumnModel().getColumn(1).setPreferredWidth(300);
        table.getColumnModel().getColumn(2).setPreferredWidth(90);
        table.getColumnModel().getColumn(3).setPreferredWidth(130);
        table.getColumnModel().getColumn(4).setPreferredWidth(130);
        table.getColumnModel().getColumn(4).setCellRenderer(UiTheme.statusRenderer());
        tableArea.add(new JScrollPane(table), BorderLayout.CENTER);
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        resultCount.setFont(UiTheme.font(12, false));
        resultCount.setForeground(UiTheme.MUTED);
        footer.add(resultCount, BorderLayout.WEST);
        footer.add(viewButton, BorderLayout.EAST);
        tableArea.add(footer, BorderLayout.SOUTH);
        list.add(tableArea, BorderLayout.CENTER);
        return list;
    }

    private void filterField(JPanel filters, GridBagConstraints cell, int column, double weight,
                             String label, JComponent input) {
        JPanel group = new JPanel(new BorderLayout(0, 6));
        group.setOpaque(false);
        JLabel caption = new JLabel(label);
        caption.setFont(UiTheme.font(12, true));
        caption.setForeground(UiTheme.MUTED);
        group.add(caption, BorderLayout.NORTH);
        group.add(input, BorderLayout.CENTER);
        cell.gridx = column;
        cell.weightx = weight;
        filters.add(group, cell);
    }

    private JPanel buildDetail() {
        JPanel detail = page();
        detail.add(backDetail, BorderLayout.NORTH);
        JPanel card = new JPanel(new BorderLayout(0, 20));
        card.setBackground(UiTheme.SURFACE);
        card.setBorder(UiTheme.cardBorder());
        JLabel heading = new JLabel("Ficha del vehículo");
        heading.setFont(UiTheme.font(20, true));
        card.add(heading, BorderLayout.NORTH);
        JPanel fields = new JPanel(new GridLayout(0, 2, 12, 14));
        fields.setOpaque(false);
        String[] labels = {"Placa", "Marca y modelo", "Año", "Kilometraje actual", "Estado",
                "VIN", "Color", "Costo de adquisición", "Fecha de adquisición", "ID vehículo"};
        for (int index = 0; index < labels.length; index++) {
            detailValues[index] = new JLabel("—");
            fields.add(UiTheme.detailGroup(labels[index], detailValues[index]));
        }
        card.add(UiTheme.formScroll(fields), BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        editButton.setVisible(canEdit);
        deleteButton.setVisible(canEdit);
        actions.add(editButton);
        actions.add(deleteButton);
        card.add(actions, BorderLayout.SOUTH);
        detail.add(card, BorderLayout.CENTER);
        return detail;
    }

    private JPanel buildForm() {
        JPanel formPage = page();
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        detailHeading.setFont(UiTheme.font(20, true));
        detailHeading.setForeground(UiTheme.TEXT);
        top.add(detailHeading, BorderLayout.WEST);
        top.add(clearButton, BorderLayout.EAST);
        formPage.add(top, BorderLayout.NORTH);
        JPanel card = new JPanel(new BorderLayout(0, 12));
        card.setBackground(UiTheme.SURFACE);
        card.setBorder(UiTheme.cardBorder());
        JPanel sections = new JPanel();
        sections.setLayout(new BoxLayout(sections, BoxLayout.Y_AXIS));
        sections.setBackground(UiTheme.SURFACE);
        sections.add(section("Identificación", field("Marca *", brand), field("Modelo *", model),
                field("Placa *", plate), field("VIN *", vin)));
        sections.add(Box.createVerticalStrut(12));
        sections.add(section("Datos del vehículo", field("Año *", year), field("Color", color),
                field("Kilometraje *", mileage), field("Estado", status)));
        sections.add(Box.createVerticalStrut(12));
        sections.add(section("Adquisición", field("Costo de adquisición *", cost),
                field("Fecha de adquisición (AAAA-MM-DD) *", acquisitionDate)));
        card.add(UiTheme.formScroll(sections), BorderLayout.CENTER);
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        footer.setOpaque(false);
        saveButton.setVisible(canEdit);
        footer.add(saveButton);
        card.add(footer, BorderLayout.SOUTH);
        formPage.add(card, BorderLayout.CENTER);
        return formPage;
    }

    private JPanel page() {
        JPanel page = new JPanel(new BorderLayout(0, UiTheme.SPACE));
        page.setBackground(UiTheme.BACKGROUND);
        page.setBorder(BorderFactory.createEmptyBorder(18, 22, 22, 22));
        return page;
    }

    private JPanel section(String title, JPanel... fields) {
        JPanel section = new JPanel(new BorderLayout(0, 12));
        section.setBackground(UiTheme.SURFACE);
        section.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel heading = new JLabel(title);
        heading.setFont(UiTheme.font(16, true));
        heading.setForeground(UiTheme.TEXT);
        section.add(heading, BorderLayout.NORTH);
        JPanel grid = new JPanel(new GridLayout(0, 2, 14, 8));
        grid.setOpaque(false);
        for (JPanel field : fields) grid.add(field);
        section.add(grid, BorderLayout.CENTER);
        section.setMaximumSize(new Dimension(Integer.MAX_VALUE, section.getPreferredSize().height));
        return section;
    }

    private JPanel field(String label, JComponent input) {
        JPanel wrapper = new JPanel(new BorderLayout(0, 3));
        wrapper.setBackground(UiTheme.SURFACE);
        JLabel caption = new JLabel(label);
        caption.setFont(UiTheme.font(12, true));
        caption.setForeground(UiTheme.TEXT);
        wrapper.add(caption, BorderLayout.NORTH);
        wrapper.add(input, BorderLayout.CENTER);
        JLabel error = new JLabel(" ");
        error.setFont(UiTheme.font(11, false));
        error.setForeground(UiTheme.ERROR);
        wrapper.add(error, BorderLayout.SOUTH);
        errors.put(input, error);
        return wrapper;
    }

    public void setCatalogs(List<Marca> brands, List<ModeloVehiculo> models) {
        modelos = List.copyOf(models);
        brand.removeAllItems();
        brands.forEach(brand::addItem);
        if (!brands.isEmpty()) brand.setSelectedIndex(0);
        filtrarModelos();
    }

    private void filtrarModelos() {
        Marca selectedBrand = (Marca) brand.getSelectedItem();
        ModeloVehiculo previous = (ModeloVehiculo) model.getSelectedItem();
        model.removeAllItems();
        if (selectedBrand == null) return;
        for (ModeloVehiculo item : modelos) if (item.idMarca() == selectedBrand.id()) model.addItem(item);
        if (previous != null && previous.idMarca() == selectedBrand.id()) selectModel(previous.id());
    }

    public void setVehiculos(List<Vehiculo> vehicles) {
        table.clearSelection();
        tableModel.setVehiculos(vehicles);
        clearForm();
        updateCount();
    }

    private void applyStatusFilter() {
        Object selected = statusFilter.getSelectedItem();
        sorter.setRowFilter(selected instanceof EstadoVehiculo estado
                ? RowFilter.regexFilter("^" + estado.etiqueta() + "$", 4) : null);
        updateCount();
    }

    private void updateCount() {
        int count = table.getRowCount();
        resultCount.setText(count + (count == 1 ? " vehículo" : " vehículos"));
    }

    public Vehiculo selectedVehiculo() {
        int row = table.getSelectedRow();
        return row < 0 ? null : tableModel.getVehiculo(table.convertRowIndexToModel(row));
    }

    public void showVehiculo(Vehiculo vehicle) {
        selectBrand(vehicle.getIdModelo()); selectModel(vehicle.getIdModelo());
        plate.setText(vehicle.getPlaca()); vin.setText(vehicle.getVin());
        year.setText(Integer.toString(vehicle.getAnio())); color.setText(vehicle.getColor());
        mileage.setText(Long.toString(vehicle.getKilometrajeActual()));
        cost.setText(vehicle.getCostoAdquisicion().toPlainString());
        acquisitionDate.setText(vehicle.getFechaAdquisicion().toString());
        status.setSelectedItem(vehicle.getEstado());
        String[] values = {vehicle.getPlaca(), vehicle.getMarca() + " " + vehicle.getNombreModelo(),
                Integer.toString(vehicle.getAnio()), Long.toString(vehicle.getKilometrajeActual()),
                vehicle.getEstado().etiqueta(), vehicle.getVin(), vehicle.getColor(),
                vehicle.getCostoAdquisicion().toPlainString(), vehicle.getFechaAdquisicion().toString(),
                Integer.toString(vehicle.getIdVehiculo())};
        for (int index = 0; index < values.length; index++)
            detailValues[index].setText(values[index] == null || values[index].isBlank() ? "—" : values[index]);
        detailValues[4].setForeground(vehicle.getEstado() == EstadoVehiculo.DISPONIBLE
                ? UiTheme.ACCENT : UiTheme.TEXT);
        detailHeading.setText("Ficha · " + vehicle.getPlaca());
        clearValidation(); setFormEditable(false); updateButtons(true);
    }

    private void selectBrand(int modelId) {
        for (ModeloVehiculo item : modelos) if (item.id() == modelId) {
            for (int index = 0; index < brand.getItemCount(); index++)
                if (brand.getItemAt(index).id() == item.idMarca()) { brand.setSelectedIndex(index); return; }
        }
    }

    private void selectModel(int modelId) {
        for (int index = 0; index < model.getItemCount(); index++)
            if (model.getItemAt(index).id() == modelId) { model.setSelectedIndex(index); return; }
    }

    public void startNew() {
        table.clearSelection(); clearFields(); clearValidation();
        detailHeading.setText("Nuevo vehículo");
        setFormEditable(true); updateButtons(false); saveButton.setEnabled(canEdit);
        ((CardLayout) cards.getLayout()).show(cards, "formulario");
        brand.requestFocusInWindow();
    }

    public void startEdit() {
        Vehiculo selected = selectedVehiculo();
        if (selected == null || !canEdit) return;
        showVehiculo(selected);
        clearValidation(); setFormEditable(true); updateButtons(true);
        saveButton.setEnabled(canEdit); editButton.setEnabled(false);
        detailHeading.setText("Editar · " + selectedVehiculo().getPlaca());
        ((CardLayout) cards.getLayout()).show(cards, "formulario");
    }

    public void showDetails() {
        Vehiculo selected = selectedVehiculo();
        if (selected == null) return;
        showVehiculo(selected);
        ((CardLayout) cards.getLayout()).show(cards, "detalle");
    }

    public void clearForm() {
        table.clearSelection(); clearFields(); clearValidation();
        detailHeading.setText("Ficha del vehículo");
        setFormEditable(false); updateButtons(false);
    }

    public void cancelForm() { showList(); }

    public void showList() {
        clearForm();
        ((CardLayout) cards.getLayout()).show(cards, "lista");
    }

    private void clearFields() {
        brand.setSelectedIndex(brand.getItemCount() == 0 ? -1 : 0);
        model.setSelectedIndex(model.getItemCount() == 0 ? -1 : 0);
        plate.setText(""); vin.setText(""); year.setText(""); color.setText("");
        mileage.setText(""); cost.setText(""); acquisitionDate.setText("");
        status.setSelectedItem(EstadoVehiculo.DISPONIBLE);
    }

    private void setFormEditable(boolean editable) {
        boolean allowed = editable && canEdit;
        brand.setEnabled(allowed); model.setEnabled(allowed);
        plate.setEditable(allowed); vin.setEditable(allowed); year.setEditable(allowed);
        color.setEditable(allowed); mileage.setEditable(allowed); cost.setEditable(allowed);
        acquisitionDate.setEditable(allowed); status.setEnabled(allowed);
    }

    private void updateButtons(boolean selected) {
        newButton.setEnabled(canEdit);
        saveButton.setEnabled(false);
        viewButton.setEnabled(selected);
        editButton.setEnabled(canEdit && selected);
        deleteButton.setEnabled(canEdit && selected);
        clearButton.setEnabled(true);
    }

    public Vehiculo readVehiculo() {
        clearValidation();
        firstInvalid = null;
        ModeloVehiculo selectedModel = (ModeloVehiculo) model.getSelectedItem();
        if (selectedModel == null) mark(model, "Selecciona un modelo.");
        String placa = plate.getText().trim();
        String codigoVin = vin.getText().trim();
        if (placa.isEmpty() || placa.length() > 15) mark(plate, "Obligatoria; máximo 15 caracteres.");
        if (codigoVin.isEmpty() || codigoVin.length() > 25) mark(vin, "Obligatorio; máximo 25 caracteres.");
        int anio = parseInt(year, 1, 65535, "Ingresa un año válido.");
        long kilometraje = parseLong(mileage, 0, 4_294_967_295L, "Ingresa un kilometraje válido.");
        String colorTexto = color.getText().trim();
        if (colorTexto.length() > 30) mark(color, "Máximo 30 caracteres.");
        BigDecimal costo = null;
        try {
            costo = new BigDecimal(cost.getText().trim());
            if (costo.signum() < 0 || costo.compareTo(new BigDecimal("9999999999.99")) > 0
                    || costo.stripTrailingZeros().scale() > 2) mark(cost, "Entre 0 y 9999999999.99; hasta 2 decimales.");
        } catch (NumberFormatException exception) { mark(cost, "Ingresa un costo válido."); }
        LocalDate fecha = null;
        try { fecha = LocalDate.parse(acquisitionDate.getText().trim()); }
        catch (DateTimeParseException exception) { mark(acquisitionDate, "Usa AAAA-MM-DD."); }
        if (firstInvalid != null) {
            firstInvalid.requestFocusInWindow();
            throw new IllegalArgumentException("Corrige los campos destacados.");
        }
        Vehiculo selected = selectedVehiculo();
        Vehiculo vehicle = new Vehiculo();
        vehicle.setIdVehiculo(selected == null ? 0 : selected.getIdVehiculo());
        vehicle.setIdModelo(selectedModel.id());
        vehicle.setPlaca(placa); vehicle.setVin(codigoVin); vehicle.setAnio(anio);
        vehicle.setColor(colorTexto); vehicle.setKilometrajeActual(kilometraje);
        vehicle.setCostoAdquisicion(costo); vehicle.setFechaAdquisicion(fecha);
        vehicle.setEstado((EstadoVehiculo) status.getSelectedItem());
        return vehicle;
    }

    private int parseInt(JTextField field, int minimum, int maximum, String message) {
        try {
            int value = Integer.parseInt(field.getText().trim());
            if (value >= minimum && value <= maximum) return value;
        } catch (NumberFormatException ignored) { }
        mark(field, message); return 0;
    }

    private long parseLong(JTextField field, long minimum, long maximum, String message) {
        try {
            long value = Long.parseLong(field.getText().trim());
            if (value >= minimum && value <= maximum) return value;
        } catch (NumberFormatException ignored) { }
        mark(field, message); return 0;
    }

    private void mark(JComponent field, String message) {
        errors.get(field).setText(message);
        field.setBorder(BorderFactory.createLineBorder(UiTheme.ERROR));
        if (firstInvalid == null) firstInvalid = field;
    }

    private void clearValidation() {
        for (Map.Entry<JComponent, JLabel> entry : errors.entrySet()) {
            entry.getValue().setText(" ");
            if (entry.getKey() instanceof JTextField field) UiTheme.input(field);
            else if (entry.getKey() instanceof JComboBox<?> combo) UiTheme.combo(combo);
        }
        firstInvalid = null;
    }

    public boolean showServiceError(String message) {
        String value = message.toLowerCase();
        JComponent field = value.contains("placa") ? plate : value.contains("vin") ? vin
                : value.contains("modelo") ? model : value.contains("año") ? year
                : value.contains("kilometraje") ? mileage : value.contains("costo") ? cost
                : value.contains("fecha") ? acquisitionDate : value.contains("color") ? color
                : value.contains("estado") ? status : null;
        if (field == null) return false;
        clearValidation(); mark(field, message);
        ((CardLayout) cards.getLayout()).show(cards, "formulario");
        field.requestFocusInWindow(); return true;
    }

    public String searchText() { return search.getText().trim(); }
    public JTextField searchField() { return search; }
    public JButton searchButton() { return searchButton; }
    public JButton refreshButton() { return refreshButton; }
    public JButton newButton() { return newButton; }
    public JButton viewButton() { return viewButton; }
    public JButton saveButton() { return saveButton; }
    public JButton editButton() { return editButton; }
    public JButton deleteButton() { return deleteButton; }
    public JButton clearButton() { return clearButton; }

    private static final class VehiculoTableModel extends AbstractTableModel {
        private final String[] columns = {"Placa", "Marca y modelo", "Año", "Kilometraje", "Estado"};
        private List<Vehiculo> vehicles = new ArrayList<>();

        public void setVehiculos(List<Vehiculo> items) { vehicles = new ArrayList<>(items); fireTableDataChanged(); }
        public Vehiculo getVehiculo(int row) { return vehicles.get(row); }
        @Override public int getRowCount() { return vehicles.size(); }
        @Override public int getColumnCount() { return columns.length; }
        @Override public String getColumnName(int column) { return columns[column]; }
        @Override public Class<?> getColumnClass(int column) {
            return column == 2 ? Integer.class : column == 3 ? Long.class : String.class;
        }
        @Override public Object getValueAt(int row, int column) {
            Vehiculo vehicle = vehicles.get(row);
            return switch (column) {
                case 0 -> vehicle.getPlaca();
                case 1 -> vehicle.getMarca() + " " + vehicle.getNombreModelo();
                case 2 -> vehicle.getAnio();
                case 3 -> vehicle.getKilometrajeActual();
                case 4 -> vehicle.getEstado().etiqueta();
                default -> "";
            };
        }
    }
}
