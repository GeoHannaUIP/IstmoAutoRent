package com.istmo.autorrent.view;

import com.istmo.autorrent.model.Empleado;
import com.istmo.autorrent.model.Rol;
import com.istmo.autorrent.model.Usuario;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public final class UsuarioView extends JPanel {
    private static final String LISTA = "lista";
    private static final String CREAR = "crear";
    private static final String ADMINISTRAR = "administrar";
    private final CardLayout cards = new CardLayout();
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Empleado", "Nombre de usuario", "Rol", "Estado"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new JTable(model);
    private final JButton newButton = new JButton("Nuevo usuario");
    private final JButton manageButton = new JButton("Administrar cuenta");
    private final JButton refreshButton = new JButton("Actualizar");
    private final JButton createButton = new JButton("Crear cuenta");
    private final JButton roleButton = new JButton("Guardar rol");
    private final JButton statusButton = new JButton();
    private final JButton resetButton = new JButton("Restablecer contraseña");
    private final JButton createBackButton = new JButton("Volver a usuarios");
    private final JButton manageBackButton = new JButton("Volver a usuarios");
    private final JComboBox<Empleado> employeeCombo = new JComboBox<>();
    private final JComboBox<Rol> createRoleCombo = new JComboBox<>();
    private final JComboBox<Rol> manageRoleCombo = new JComboBox<>();
    private final JTextField usernameField = new JTextField(24);
    private final JPasswordField passwordField = new JPasswordField(24);
    private final JPasswordField confirmField = new JPasswordField(24);
    private final JPasswordField resetPasswordField = new JPasswordField(24);
    private final JPasswordField resetConfirmField = new JPasswordField(24);
    private final JLabel availableMessage = new JLabel(" ");
    private final JLabel accountLabel = new JLabel();
    private final JLabel accountStatus = new JLabel();
    private List<Usuario> usuarios = List.of();
    private Usuario selected;

    public UsuarioView() {
        setLayout(cards);
        setBackground(UiTheme.BACKGROUND);
        add(buildList(), LISTA);
        add(buildCreate(), CREAR);
        add(buildManage(), ADMINISTRAR);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        UiTheme.table(table);
        table.getColumnModel().getColumn(0).setPreferredWidth(280);
        table.getColumnModel().getColumn(1).setPreferredWidth(220);
        table.getColumnModel().getColumn(2).setPreferredWidth(160);
        table.getColumnModel().getColumn(3).setPreferredWidth(130);
        table.getColumnModel().getColumn(3).setCellRenderer(UiTheme.statusRenderer());
        table.getSelectionModel().addListSelectionListener(event ->
                manageButton.setEnabled(table.getSelectedRow() >= 0));
        manageButton.setEnabled(false);
        UiTheme.primary(newButton);
        UiTheme.primary(createButton);
        UiTheme.primary(roleButton);
        UiTheme.primary(resetButton);
        for (JButton button : new JButton[]{manageButton, refreshButton, statusButton,
                createBackButton, manageBackButton}) UiTheme.secondary(button);
        for (JTextField field : new JTextField[]{usernameField, passwordField, confirmField,
                resetPasswordField, resetConfirmField}) UiTheme.input(field);
        for (JComboBox<?> combo : new JComboBox<?>[]{employeeCombo, createRoleCombo, manageRoleCombo})
            UiTheme.combo(combo);
        cards.show(this, LISTA);
    }

    private JPanel buildList() {
        JPanel page = page();
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(refreshButton, BorderLayout.EAST);
        page.add(top, BorderLayout.NORTH);
        JPanel card = new JPanel(new BorderLayout(0, 12));
        card.setBackground(UiTheme.SURFACE);
        card.setBorder(UiTheme.cardBorder());
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(UiTheme.SURFACE);
        card.add(scroll, BorderLayout.CENTER);
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        footer.setOpaque(false);
        footer.add(manageButton);
        card.add(footer, BorderLayout.SOUTH);
        page.add(card, BorderLayout.CENTER);
        return page;
    }

    private JPanel buildCreate() {
        JPanel page = page();
        page.add(heading("Nueva cuenta", createBackButton), BorderLayout.NORTH);
        JPanel fields = form();
        addField(fields, "Empleado activo sin cuenta", employeeCombo);
        addField(fields, "Nombre de usuario", usernameField);
        addField(fields, "Rol", createRoleCombo);
        addField(fields, "Contraseña inicial (mínimo 12 caracteres)", passwordField);
        addField(fields, "Confirmar contraseña", confirmField);
        availableMessage.setForeground(UiTheme.ERROR);
        fields.add(availableMessage);
        page.add(wrapForm(fields), BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        actions.setOpaque(false);
        actions.add(createButton);
        page.add(actions, BorderLayout.SOUTH);
        return page;
    }

    private JPanel buildManage() {
        JPanel page = page();
        page.add(heading("Administrar cuenta", manageBackButton), BorderLayout.NORTH);
        JPanel fields = form();
        accountLabel.setFont(UiTheme.font(17, true));
        fields.add(accountLabel);
        fields.add(Box.createVerticalStrut(5));
        accountStatus.setForeground(UiTheme.MUTED);
        fields.add(accountStatus);
        fields.add(Box.createVerticalStrut(18));
        addField(fields, "Rol", manageRoleCombo);
        fields.add(roleButton);
        fields.add(Box.createVerticalStrut(20));
        fields.add(statusButton);
        fields.add(Box.createVerticalStrut(26));
        JLabel resetTitle = new JLabel("Restablecer contraseña");
        resetTitle.setFont(UiTheme.font(16, true));
        fields.add(resetTitle);
        fields.add(Box.createVerticalStrut(12));
        addField(fields, "Nueva contraseña (mínimo 12 caracteres)", resetPasswordField);
        addField(fields, "Confirmar nueva contraseña", resetConfirmField);
        fields.add(resetButton);
        page.add(wrapForm(fields), BorderLayout.CENTER);
        return page;
    }

    private JPanel page() {
        JPanel panel = new JPanel(new BorderLayout(0, UiTheme.SPACE));
        panel.setBackground(UiTheme.BACKGROUND);
        panel.setBorder(BorderFactory.createEmptyBorder(18, 22, 22, 22));
        return panel;
    }

    private JPanel heading(String text, JButton back) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setOpaque(false);
        JLabel title = new JLabel(text);
        title.setFont(UiTheme.font(21, true));
        title.setForeground(UiTheme.TEXT);
        panel.add(title, BorderLayout.WEST);
        panel.add(back, BorderLayout.EAST);
        return panel;
    }

    private JPanel form() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(UiTheme.SURFACE);
        panel.setBorder(UiTheme.cardBorder());
        return panel;
    }

    private JComponent wrapForm(JPanel form) {
        JPanel holder = new JPanel(new BorderLayout());
        holder.setOpaque(false);
        holder.add(form, BorderLayout.NORTH);
        JPanel width = new JPanel(new BorderLayout());
        width.setOpaque(false);
        width.add(holder, BorderLayout.WEST);
        JScrollPane scroll = new JScrollPane(width);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(UiTheme.BACKGROUND);
        return scroll;
    }

    private void addField(JPanel form, String label, JComponent field) {
        JPanel group = UiTheme.fieldGroup(label, field);
        group.setAlignmentX(Component.LEFT_ALIGNMENT);
        group.setMaximumSize(new Dimension(520, group.getPreferredSize().height));
        form.add(group);
        form.add(Box.createVerticalStrut(16));
    }

    public void setData(List<Usuario> usuarios, List<Rol> roles, List<Empleado> empleados) {
        this.usuarios = List.copyOf(usuarios);
        model.setRowCount(0);
        for (Usuario usuario : usuarios) model.addRow(new Object[]{usuario.empleado(), usuario.nombreUsuario(),
                usuario.rol(), usuario.activo() ? "Activo" : "Inactivo"});
        manageButton.setEnabled(false);
        createRoleCombo.removeAllItems();
        manageRoleCombo.removeAllItems();
        for (Rol rol : roles) {
            createRoleCombo.addItem(rol);
            manageRoleCombo.addItem(rol);
        }
        employeeCombo.removeAllItems();
        for (Empleado empleado : empleados) employeeCombo.addItem(empleado);
        boolean available = !empleados.isEmpty();
        availableMessage.setText(available ? " " : "Primero debes registrar o activar un empleado");
        createButton.setEnabled(available);
    }

    public void showList() {
        selected = null;
        table.clearSelection();
        cards.show(this, LISTA);
    }

    public void showCreate() {
        usernameField.setText("");
        passwordField.setText("");
        confirmField.setText("");
        cards.show(this, CREAR);
    }

    public void showManage() {
        int row = table.getSelectedRow();
        if (row < 0) return;
        selected = usuarios.get(table.convertRowIndexToModel(row));
        accountLabel.setText(selected.empleado() + " · " + selected.nombreUsuario());
        accountStatus.setText(selected.activo() ? "Cuenta activa" : "Cuenta inactiva");
        statusButton.setText(selected.activo() ? "Desactivar cuenta" : "Activar cuenta");
        for (int index = 0; index < manageRoleCombo.getItemCount(); index++) {
            if (manageRoleCombo.getItemAt(index).id() == selected.idRol()) {
                manageRoleCombo.setSelectedIndex(index);
                break;
            }
        }
        resetPasswordField.setText("");
        resetConfirmField.setText("");
        cards.show(this, ADMINISTRAR);
    }

    public Usuario selected() { return selected; }
    public Empleado employee() { return (Empleado) employeeCombo.getSelectedItem(); }
    public Rol createRole() { return (Rol) createRoleCombo.getSelectedItem(); }
    public Rol manageRole() { return (Rol) manageRoleCombo.getSelectedItem(); }
    public JTextField usernameField() { return usernameField; }
    public JPasswordField passwordField() { return passwordField; }
    public JPasswordField confirmField() { return confirmField; }
    public JPasswordField resetPasswordField() { return resetPasswordField; }
    public JPasswordField resetConfirmField() { return resetConfirmField; }
    public JButton newButton() { return newButton; }
    public JButton manageButton() { return manageButton; }
    public JButton refreshButton() { return refreshButton; }
    public JButton createButton() { return createButton; }
    public JButton roleButton() { return roleButton; }
    public JButton statusButton() { return statusButton; }
    public JButton resetButton() { return resetButton; }
    public JButton createBackButton() { return createBackButton; }
    public JButton manageBackButton() { return manageBackButton; }
}
