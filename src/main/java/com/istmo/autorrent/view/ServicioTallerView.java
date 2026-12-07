package com.istmo.autorrent.view;

import com.istmo.autorrent.model.ServicioTaller;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public final class ServicioTallerView extends JPanel {
    private final CardLayout cards = new CardLayout();
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Servicio", "Categoría", "Descripción"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new JTable(model);
    private final JTextField nombre = new JTextField(32);
    private final JComboBox<String> categoria = new JComboBox<>(new String[]{"mantenimiento", "chapisteria"});
    private final JTextArea descripcion = new JTextArea(5, 32);
    private final JButton guardar = new JButton("Guardar");
    private final JButton nuevo = new JButton("Nuevo servicio");
    private final JButton actualizar = new JButton("Actualizar");
    private final JButton detalle = new JButton("Ver detalle");
    private final JButton editar = new JButton("Editar servicio");
    private final JButton volverDetalle = new JButton("Volver a servicios");
    private final JButton volverFormulario = new JButton("Volver a servicios");
    private final JLabel formTitle = new JLabel("Nuevo servicio");
    private final JLabel detailName = new JLabel();
    private final JLabel detailCategory = new JLabel();
    private final JTextArea detailDescription = new JTextArea();
    private List<ServicioTaller> servicios = List.of();
    private ServicioTaller editing;

    public ServicioTallerView() {
        setLayout(cards);
        setBackground(UiTheme.BACKGROUND);
        UiTheme.table(table);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getColumnModel().getColumn(0).setPreferredWidth(220);
        table.getColumnModel().getColumn(1).setPreferredWidth(150);
        table.getColumnModel().getColumn(2).setPreferredWidth(440);
        table.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) detalle.setEnabled(selected() != null);
        });
        detalle.setEnabled(false);
        UiTheme.input(nombre);
        UiTheme.input(descripcion);
        UiTheme.combo(categoria);
        descripcion.setLineWrap(true);
        descripcion.setWrapStyleWord(true);
        categoria.setRenderer((list, value, index, selected, focus) -> {
            JLabel label = new JLabel(categoryLabel(value));
            label.setFont(UiTheme.font(13, false));
            label.setOpaque(true);
            label.setBackground(selected ? UiTheme.ACCENT_LIGHT : UiTheme.SURFACE);
            label.setForeground(UiTheme.TEXT);
            label.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
            return label;
        });
        UiTheme.primary(nuevo);
        UiTheme.primary(guardar);
        for (JButton button : new JButton[]{actualizar, detalle, editar, volverDetalle, volverFormulario})
            UiTheme.secondary(button);
        add(buildList(), "lista");
        add(buildDetail(), "detalle");
        add(buildForm(), "formulario");
        cards.show(this, "lista");
    }

    private JPanel buildList() {
        JPanel page = page();
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JLabel label = new JLabel("Catálogo de servicios");
        label.setFont(UiTheme.font(15, true));
        top.add(label, BorderLayout.WEST);
        top.add(actualizar, BorderLayout.EAST);
        page.add(top, BorderLayout.NORTH);
        JPanel card = new JPanel(new BorderLayout(0, 12));
        card.setBackground(UiTheme.SURFACE);
        card.setBorder(UiTheme.cardBorder());
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(UiTheme.SURFACE);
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
        page.add(heading(new JLabel("Ficha del servicio"), volverDetalle), BorderLayout.NORTH);
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(UiTheme.SURFACE);
        card.setBorder(UiTheme.cardBorder());
        JPanel fields = new JPanel();
        fields.setLayout(new BoxLayout(fields, BoxLayout.Y_AXIS));
        fields.setOpaque(false);
        addDetail(fields, "Servicio", detailName);
        addDetail(fields, "Categoría", detailCategory);
        detailDescription.setEditable(false);
        detailDescription.setFocusable(false);
        detailDescription.setOpaque(false);
        detailDescription.setFont(UiTheme.font(14, false));
        detailDescription.setForeground(UiTheme.TEXT);
        detailDescription.setLineWrap(true);
        detailDescription.setWrapStyleWord(true);
        addDetail(fields, "Descripción", detailDescription);
        card.add(fields, BorderLayout.NORTH);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        actions.setOpaque(false);
        actions.add(editar);
        card.add(actions, BorderLayout.SOUTH);
        page.add(card, BorderLayout.CENTER);
        return page;
    }

    private JPanel buildForm() {
        JPanel page = page();
        page.add(heading(formTitle, volverFormulario), BorderLayout.NORTH);
        JPanel fields = new JPanel();
        fields.setLayout(new BoxLayout(fields, BoxLayout.Y_AXIS));
        fields.setBackground(UiTheme.SURFACE);
        fields.setBorder(UiTheme.cardBorder());
        addField(fields, "Servicio *", nombre);
        addField(fields, "Categoría *", categoria);
        JScrollPane descriptionScroll = new JScrollPane(descripcion);
        descriptionScroll.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER, 1, true));
        addField(fields, "Descripción", descriptionScroll);
        JPanel holder = new JPanel(new BorderLayout());
        holder.setOpaque(false);
        holder.add(fields, BorderLayout.NORTH);
        JPanel width = new JPanel(new BorderLayout());
        width.setOpaque(false);
        width.add(holder, BorderLayout.WEST);
        JScrollPane scroll = new JScrollPane(width);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(UiTheme.BACKGROUND);
        page.add(scroll, BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        actions.setOpaque(false);
        actions.add(guardar);
        page.add(actions, BorderLayout.SOUTH);
        return page;
    }

    private JPanel page() {
        JPanel panel = new JPanel(new BorderLayout(0, UiTheme.SPACE));
        panel.setBackground(UiTheme.BACKGROUND);
        panel.setBorder(BorderFactory.createEmptyBorder(18, 22, 22, 22));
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

    private void addField(JPanel fields, String text, JComponent field) {
        JLabel label = new JLabel(text);
        label.setFont(UiTheme.font(13, true));
        label.setForeground(UiTheme.TEXT);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.setMaximumSize(new Dimension(520, field instanceof JScrollPane ? 125 : UiTheme.CONTROL_HEIGHT));
        fields.add(label);
        fields.add(Box.createVerticalStrut(6));
        fields.add(field);
        fields.add(Box.createVerticalStrut(18));
    }

    private void addDetail(JPanel fields, String text, JComponent value) {
        JLabel label = new JLabel(text);
        label.setFont(UiTheme.font(12, true));
        label.setForeground(UiTheme.MUTED);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        value.setAlignmentX(Component.LEFT_ALIGNMENT);
        fields.add(label);
        fields.add(Box.createVerticalStrut(5));
        fields.add(value);
        fields.add(Box.createVerticalStrut(18));
    }

    public void setServicios(List<ServicioTaller> items) {
        table.clearSelection();
        servicios = List.copyOf(items);
        model.setRowCount(0);
        for (ServicioTaller item : items)
            model.addRow(new Object[]{item.nombre(), categoryLabel(item.categoria()),
                    item.descripcion() == null ? "—" : item.descripcion()});
        detalle.setEnabled(false);
    }

    public ServicioTaller selected() {
        int index = table.getSelectedRow();
        return index < 0 ? null : servicios.get(table.convertRowIndexToModel(index));
    }

    public void showDetail() {
        ServicioTaller item = selected();
        if (item == null) return;
        editing = item;
        detailName.setText(item.nombre());
        detailCategory.setText(categoryLabel(item.categoria()));
        detailDescription.setText(item.descripcion() == null || item.descripcion().isBlank()
                ? "Sin descripción" : item.descripcion());
        cards.show(this, "detalle");
    }

    public void startEdit() {
        if (editing == null) return;
        formTitle.setText("Editar servicio");
        nombre.setText(editing.nombre());
        categoria.setSelectedItem(editing.categoria());
        descripcion.setText(editing.descripcion() == null ? "" : editing.descripcion());
        cards.show(this, "formulario");
        nombre.requestFocusInWindow();
    }

    public void startNew() {
        editing = null;
        table.clearSelection();
        formTitle.setText("Nuevo servicio");
        nombre.setText("");
        categoria.setSelectedIndex(0);
        descripcion.setText("");
        cards.show(this, "formulario");
        nombre.requestFocusInWindow();
    }

    public void showList() { cards.show(this, "lista"); }

    public ServicioTaller leer() {
        return new ServicioTaller(editing == null ? 0 : editing.id(), nombre.getText(),
                (String) categoria.getSelectedItem(), descripcion.getText());
    }

    public void limpiar() {
        editing = null;
        table.clearSelection();
        nombre.setText("");
        descripcion.setText("");
        categoria.setSelectedIndex(0);
        showList();
    }

    private static String categoryLabel(String value) {
        return "chapisteria".equals(value) ? "Chapistería" : "Mantenimiento";
    }

    public JButton guardarButton() { return guardar; }
    public JButton nuevoButton() { return nuevo; }
    public JButton actualizarButton() { return actualizar; }
    public JButton detalleButton() { return detalle; }
    public JButton editarButton() { return editar; }
    public JButton volverDetalleButton() { return volverDetalle; }
    public JButton volverFormularioButton() { return volverFormulario; }
}
