package com.istmo.autorrent.view;

import com.istmo.autorrent.model.Empleado;

import javax.swing.*;
import java.awt.*;
import java.util.List;

public final class ConfiguracionInicialView extends JPanel {
    private final JComboBox<Empleado> employee = new JComboBox<>();
    private final JTextField username = new JTextField(20);
    private final JPasswordField password = new JPasswordField(20);
    private final JPasswordField confirmation = new JPasswordField(20);
    private final JButton createButton = new JButton("Crear administrador");

    public ConfiguracionInicialView(List<Empleado> employees) {
        setLayout(new BorderLayout());
        setBackground(UiTheme.BACKGROUND);
        employees.forEach(employee::addItem);
        JPanel content = new JPanel(new BorderLayout(8, 14));
        content.setBackground(UiTheme.SURFACE);
        content.setBorder(UiTheme.cardBorder());
        content.setPreferredSize(new Dimension(530, 340));
        JLabel heading = new JLabel("ISTMO AutoRent · Primera cuenta");
        heading.setFont(UiTheme.font(21, true));
        heading.setForeground(UiTheme.NAVY);
        content.add(heading, BorderLayout.NORTH);
        JPanel form = new JPanel(new GridLayout(0, 2, 10, 10));
        form.setOpaque(false);
        form.add(new JLabel("Empleado activo")); form.add(employee);
        form.add(new JLabel("Nombre de usuario")); form.add(username);
        form.add(new JLabel("Contraseña (mínimo 12 caracteres)")); form.add(password);
        form.add(new JLabel("Confirmar contraseña")); form.add(confirmation);
        content.add(form, BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.setOpaque(false);
        createButton.setEnabled(!employees.isEmpty());
        UiTheme.primary(createButton);
        actions.add(createButton);
        content.add(actions, BorderLayout.SOUTH);
        if (employees.isEmpty()) {
            content.add(new JLabel("Primero debe existir un empleado activo sin cuenta."), BorderLayout.WEST);
        }
        for (JTextField field : new JTextField[]{username, password, confirmation}) UiTheme.input(field);
        JPanel center = new JPanel(new GridBagLayout());
        center.setOpaque(false);
        center.add(content);
        add(center, BorderLayout.CENTER);
    }

    public Empleado selectedEmployee() { return (Empleado) employee.getSelectedItem(); }
    public JTextField usernameField() { return username; }
    public JPasswordField passwordField() { return password; }
    public JPasswordField confirmationField() { return confirmation; }
    public JButton createButton() { return createButton; }
}
