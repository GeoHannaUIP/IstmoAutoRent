package com.istmo.autorrent.view;

import javax.swing.*;
import java.awt.*;

public final class LoginView extends JPanel {
    private final JTextField username = new JTextField(20);
    private final JPasswordField password = new JPasswordField(20);
    private final JButton loginButton = new JButton("Iniciar sesión");

    public LoginView() {
        setLayout(new BorderLayout());
        setBackground(UiTheme.BACKGROUND);
        JPanel card = new JPanel(new BorderLayout(0, 22));
        card.setBackground(UiTheme.SURFACE);
        card.setBorder(UiTheme.cardBorder());
        card.setPreferredSize(new Dimension(420, 340));
        JLabel brand = new JLabel("ISTMO AutoRent", SwingConstants.CENTER);
        brand.setFont(UiTheme.font(25, true));
        brand.setForeground(UiTheme.NAVY);
        card.add(brand, BorderLayout.NORTH);
        JPanel form = new JPanel(new GridLayout(0, 1, 0, 8));
        form.setOpaque(false);
        JLabel welcome = new JLabel("Inicia sesión para continuar");
        welcome.setFont(UiTheme.font(14, false));
        welcome.setForeground(UiTheme.MUTED);
        form.add(welcome);
        JLabel usernameLabel = new JLabel("Nombre de usuario");
        usernameLabel.setFont(UiTheme.font(12, true));
        usernameLabel.setForeground(UiTheme.MUTED);
        form.add(usernameLabel);
        UiTheme.input(username);
        username.setPreferredSize(new Dimension(username.getPreferredSize().width, UiTheme.CONTROL_HEIGHT));
        form.add(username);
        JLabel passwordLabel = new JLabel("Contraseña");
        passwordLabel.setFont(UiTheme.font(12, true));
        passwordLabel.setForeground(UiTheme.MUTED);
        form.add(passwordLabel);
        UiTheme.input(password);
        password.setPreferredSize(new Dimension(password.getPreferredSize().width, UiTheme.CONTROL_HEIGHT));
        form.add(password);
        card.add(form, BorderLayout.CENTER);
        UiTheme.primary(loginButton);
        card.add(loginButton, BorderLayout.SOUTH);
        JPanel center = new JPanel(new GridBagLayout());
        center.setOpaque(false);
        center.add(card);
        add(center, BorderLayout.CENTER);
    }

    public JTextField usernameField() { return username; }
    public JPasswordField passwordField() { return password; }
    public JButton loginButton() { return loginButton; }
}
