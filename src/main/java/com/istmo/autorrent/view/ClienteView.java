package com.istmo.autorrent.view;

import com.istmo.autorrent.model.Cliente;
import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public final class ClienteView extends JPanel {
    private final JTextField search = new JTextField(28);
    private final JButton searchButton = new JButton("Buscar");
    private final JButton newButton = new JButton("Nuevo cliente");
    private final JButton saveButton = new JButton("Guardar");
    private final JButton editButton = new JButton("Editar");
    private final JButton deleteButton = new JButton("Eliminar");
    private final JButton clearButton = new JButton("Volver a clientes");
    private final JButton backDetail = new JButton("Volver a clientes");
    private final JButton detailButton = new JButton("Ver detalle");
    private final JButton refreshButton = new JButton("Actualizar");
    private final JTextField type = new JTextField(20);
    private final JTextField number = new JTextField(30);
    private final JTextField names = new JTextField(30);
    private final JTextField surnames = new JTextField(30);
    private final JTextField phone = new JTextField(25);
    private final JTextField email = new JTextField(30);
    private final JTextField address = new JTextField(40);
    private final ClienteTableModel tableModel = new ClienteTableModel();
    private final JTable table = new JTable(tableModel);
    private final JPanel cards = new JPanel(new CardLayout());
    private final JLabel[] detailValues = new JLabel[8];
    private final JLabel formTitle = new JLabel("Nuevo cliente");

    public ClienteView() {
        setLayout(new BorderLayout());
        setBackground(UiTheme.BACKGROUND);
        styleControls();
        cards.add(buildList(), "lista");
        cards.add(buildDetail(), "detalle");
        cards.add(buildForm(), "formulario");
        add(cards, BorderLayout.CENTER);
        table.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) detailButton.setEnabled(selectedCliente() != null);
        });
        detailButton.setEnabled(false);
        backDetail.addActionListener(event -> showList());
        setFormEditable(false);
        saveButton.setEnabled(false);
    }

    private void styleControls() {
        for (JButton button : new JButton[]{refreshButton, detailButton, editButton, deleteButton,
                clearButton, backDetail}) UiTheme.secondary(button);
        for (JButton button : new JButton[]{newButton, saveButton}) UiTheme.primary(button);
        UiTheme.secondary(searchButton);
        for (JTextField field : new JTextField[]{search, type, number, names, surnames, phone, email, address})
            UiTheme.input(field);
        Dimension size = search.getPreferredSize();
        search.setPreferredSize(new Dimension(size.width, UiTheme.CONTROL_HEIGHT));
    }

    private JPanel buildList() {
        JPanel list = page();
        JPanel filters = new JPanel(new BorderLayout(12, 0));
        filters.setBackground(UiTheme.SURFACE);
        filters.setBorder(UiTheme.cardBorder());
        JPanel query = new JPanel(new BorderLayout(0, 6));
        query.setOpaque(false);
        JLabel caption = new JLabel("Nombre, apellido o identificación");
        caption.setFont(UiTheme.font(12, true));
        caption.setForeground(UiTheme.MUTED);
        query.add(caption, BorderLayout.NORTH);
        query.add(search, BorderLayout.CENTER);
        filters.add(query, BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 16));
        actions.setOpaque(false);
        actions.add(searchButton);
        actions.add(refreshButton);
        filters.add(actions, BorderLayout.EAST);
        list.add(filters, BorderLayout.NORTH);

        JPanel tableCard = new JPanel(new BorderLayout(0, 12));
        tableCard.setBackground(UiTheme.SURFACE);
        tableCard.setBorder(UiTheme.cardBorder());
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true);
        UiTheme.table(table);
        table.getColumnModel().getColumn(0).setPreferredWidth(240);
        table.getColumnModel().getColumn(1).setPreferredWidth(200);
        table.getColumnModel().getColumn(2).setPreferredWidth(130);
        table.getColumnModel().getColumn(3).setPreferredWidth(220);
        tableCard.add(new JScrollPane(table), BorderLayout.CENTER);
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        footer.setOpaque(false);
        footer.add(detailButton);
        tableCard.add(footer, BorderLayout.SOUTH);
        list.add(tableCard, BorderLayout.CENTER);
        return list;
    }

    private JPanel buildDetail() {
        JPanel detail = page();
        detail.add(backDetail, BorderLayout.NORTH);
        JPanel card = new JPanel(new BorderLayout(0, 20));
        card.setBackground(UiTheme.SURFACE);
        card.setBorder(UiTheme.cardBorder());
        JLabel title = new JLabel("Ficha del cliente");
        title.setFont(UiTheme.font(20, true));
        card.add(title, BorderLayout.NORTH);
        JPanel fields = new JPanel(new GridLayout(0, 2, 12, 14));
        fields.setOpaque(false);
        String[] labels = {"ID", "Tipo de identificación", "Número de identificación", "Nombres",
                "Apellidos", "Teléfono", "Correo", "Dirección"};
        for (int index = 0; index < labels.length; index++) {
            detailValues[index] = new JLabel("—");
            fields.add(UiTheme.detailGroup(labels[index], detailValues[index]));
        }
        card.add(UiTheme.formScroll(fields), BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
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
        formTitle.setFont(UiTheme.font(20, true));
        top.add(formTitle, BorderLayout.WEST);
        top.add(clearButton, BorderLayout.EAST);
        formPage.add(top, BorderLayout.NORTH);
        JPanel card = new JPanel(new BorderLayout(0, 20));
        card.setBackground(UiTheme.SURFACE);
        card.setBorder(UiTheme.cardBorder());
        JPanel fields = new JPanel(new GridLayout(0, 2, 12, 14));
        fields.setOpaque(false);
        addField(fields, "Tipo de identificación *", type);
        addField(fields, "Número de identificación *", number);
        addField(fields, "Nombres *", names);
        addField(fields, "Apellidos *", surnames);
        addField(fields, "Teléfono", phone);
        addField(fields, "Correo", email);
        addField(fields, "Dirección", address);
        card.add(UiTheme.formScroll(fields), BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        actions.setOpaque(false);
        actions.add(saveButton);
        card.add(actions, BorderLayout.SOUTH);
        formPage.add(card, BorderLayout.CENTER);
        return formPage;
    }

    private JPanel page() {
        JPanel page = new JPanel(new BorderLayout(0, UiTheme.SPACE));
        page.setBackground(UiTheme.BACKGROUND);
        page.setBorder(BorderFactory.createEmptyBorder(18, 22, 22, 22));
        return page;
    }

    private void addField(JPanel form, String label, JTextField field) {
        form.add(UiTheme.fieldGroup(label, field));
    }

    public void setClientes(List<Cliente> clientes) {
        table.clearSelection();
        tableModel.setClientes(clientes);
        detailButton.setEnabled(false);
    }

    public Cliente selectedCliente() {
        int row = table.getSelectedRow();
        return row < 0 ? null : tableModel.getCliente(table.convertRowIndexToModel(row));
    }

    public void showDetail() {
        Cliente selected = selectedCliente();
        if (selected == null) return;
        String[] values = {Integer.toString(selected.getIdCliente()), selected.getTipoIdentificacion(),
                selected.getNumeroIdentificacion(), selected.getNombres(), selected.getApellidos(),
                selected.getTelefono(), selected.getCorreo(), selected.getDireccion()};
        for (int index = 0; index < values.length; index++) {
            String value = values[index] == null || values[index].isBlank() ? "—" : values[index];
            detailValues[index].setText(value);
            detailValues[index].setToolTipText(value);
        }
        ((CardLayout) cards.getLayout()).show(cards, "detalle");
    }

    private void populateForm(Cliente cliente) {
        type.setText(cliente.getTipoIdentificacion());
        number.setText(cliente.getNumeroIdentificacion());
        names.setText(cliente.getNombres());
        surnames.setText(cliente.getApellidos());
        phone.setText(cliente.getTelefono());
        email.setText(cliente.getCorreo());
        address.setText(cliente.getDireccion());
    }

    public void startNew() {
        clearForm();
        formTitle.setText("Nuevo cliente");
        setFormEditable(true);
        saveButton.setEnabled(true);
        ((CardLayout) cards.getLayout()).show(cards, "formulario");
        type.requestFocusInWindow();
    }

    public void startEdit() {
        Cliente selected = selectedCliente();
        if (selected == null) return;
        populateForm(selected);
        formTitle.setText("Editar cliente");
        setFormEditable(true);
        saveButton.setEnabled(true);
        ((CardLayout) cards.getLayout()).show(cards, "formulario");
    }

    public void showList() {
        clearForm();
        ((CardLayout) cards.getLayout()).show(cards, "lista");
    }

    public void clearForm() {
        table.clearSelection();
        clearFields();
        setFormEditable(false);
        saveButton.setEnabled(false);
    }

    public Cliente readCliente() {
        Cliente selected = selectedCliente();
        return new Cliente(selected == null ? 0 : selected.getIdCliente(), type.getText(), number.getText(),
                names.getText(), surnames.getText(), phone.getText(), email.getText(), address.getText());
    }

    private void clearFields() {
        type.setText(""); number.setText(""); names.setText(""); surnames.setText("");
        phone.setText(""); email.setText(""); address.setText("");
    }

    private void setFormEditable(boolean editable) {
        for (JTextField field : new JTextField[]{type, number, names, surnames, phone, email, address})
            field.setEditable(editable);
    }

    public String searchText() { return search.getText().trim(); }
    public JTextField searchField() { return search; }
    public JButton searchButton() { return searchButton; }
    public JButton newButton() { return newButton; }
    public JButton detailButton() { return detailButton; }
    public JButton saveButton() { return saveButton; }
    public JButton editButton() { return editButton; }
    public JButton deleteButton() { return deleteButton; }
    public JButton clearButton() { return clearButton; }
    public JButton refreshButton() { return refreshButton; }

    private static final class ClienteTableModel extends AbstractTableModel {
        private final String[] columns = {"Nombre completo", "Identificación", "Teléfono", "Correo"};
        private List<Cliente> clientes = new ArrayList<>();

        public void setClientes(List<Cliente> items) {
            clientes = new ArrayList<>(items);
            fireTableDataChanged();
        }
        public Cliente getCliente(int row) { return clientes.get(row); }
        @Override public int getRowCount() { return clientes.size(); }
        @Override public int getColumnCount() { return columns.length; }
        @Override public String getColumnName(int column) { return columns[column]; }
        @Override public Object getValueAt(int row, int column) {
            Cliente cliente = clientes.get(row);
            return switch (column) {
                case 0 -> cliente.getNombres() + " " + cliente.getApellidos();
                case 1 -> cliente.getTipoIdentificacion() + " · " + cliente.getNumeroIdentificacion();
                case 2 -> cliente.getTelefono();
                case 3 -> cliente.getCorreo();
                default -> "";
            };
        }
    }
}
