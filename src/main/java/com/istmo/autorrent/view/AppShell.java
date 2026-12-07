package com.istmo.autorrent.view;

import com.istmo.autorrent.model.SesionUsuario;
import com.istmo.autorrent.security.ControlAcceso;
import javax.swing.*;
import java.awt.*;
import java.util.function.Consumer;

public final class AppShell {
    private AppShell() { }

    public static JPanel sidebar(SesionUsuario session, ControlAcceso.Permiso active,
                                 Consumer<ControlAcceso.Permiso> navigate, Runnable home, JButton logout) {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(UiTheme.NAVY);
        sidebar.setPreferredSize(new Dimension(240, 0));

        JPanel brand = new JPanel(new GridLayout(0, 1));
        brand.setBackground(UiTheme.NAVY);
        brand.setBorder(BorderFactory.createEmptyBorder(24, 22, 20, 14));
        JLabel name = new JLabel("ISTMO AutoRent");
        name.setForeground(Color.WHITE);
        name.setFont(UiTheme.font(19, true));
        brand.add(name);
        sidebar.add(brand, BorderLayout.NORTH);

        JPanel links = new JPanel();
        links.setLayout(new BoxLayout(links, BoxLayout.Y_AXIS));
        links.setBackground(UiTheme.NAVY);
        links.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
        links.add(item("Inicio", null, active == null, home));
        group(links, session, "OPERACIONES", active, navigate,
                new Entry("Clientes", ControlAcceso.Permiso.CLIENTES),
                new Entry("Vehículos", ControlAcceso.Permiso.VEHICULOS),
                new Entry("Alquileres", ControlAcceso.Permiso.ALQUILERES),
                new Entry("Ventas", ControlAcceso.Permiso.VENTAS));
        group(links, session, "TALLER", active, navigate,
                new Entry("Órdenes de trabajo", ControlAcceso.Permiso.ORDENES_TRABAJO),
                new Entry("Servicios de taller", ControlAcceso.Permiso.SERVICIOS_TALLER));
        group(links, session, "REPORTES", active, navigate,
                new Entry("Reportes", ControlAcceso.Permiso.REPORTES));
        group(links, session, "ADMINISTRACIÓN", active, navigate,
                new Entry("Usuarios", ControlAcceso.Permiso.USUARIOS),
                new Entry("Respaldo y recuperación", ControlAcceso.Permiso.RESPALDO_RECUPERACION));
        JScrollPane scroll = new JScrollPane(links);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(UiTheme.NAVY);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(12);
        sidebar.add(scroll, BorderLayout.CENTER);

        JPanel account = new JPanel();
        account.setLayout(new BoxLayout(account, BoxLayout.Y_AXIS));
        account.setBackground(UiTheme.NAVY);
        account.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, UiTheme.NAVY_SELECTED),
                BorderFactory.createEmptyBorder(14, 18, 18, 18)));
        JLabel user = new JLabel(session.nombreVisible());
        user.setFont(UiTheme.font(13, true));
        user.setForeground(Color.WHITE);
        user.setToolTipText(session.nombreVisible());
        user.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel role = new JLabel(session.rol());
        role.setFont(UiTheme.font(11, false));
        role.setForeground(UiTheme.NAVY_MUTED);
        role.setAlignmentX(Component.LEFT_ALIGNMENT);
        logout.setAlignmentX(Component.LEFT_ALIGNMENT);
        logout.setMaximumSize(new Dimension(Integer.MAX_VALUE, 37));
        logout.setHorizontalAlignment(SwingConstants.LEFT);
        logout.setFont(UiTheme.font(12, true));
        logout.setForeground(Color.WHITE);
        logout.setBackground(UiTheme.NAVY_SELECTED);
        logout.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        logout.setFocusPainted(true);
        logout.setOpaque(true);
        account.add(user);
        account.add(Box.createVerticalStrut(3));
        account.add(role);
        account.add(Box.createVerticalStrut(12));
        account.add(logout);
        sidebar.add(account, BorderLayout.SOUTH);
        return sidebar;
    }

    private static void group(JPanel links, SesionUsuario session, String title, ControlAcceso.Permiso active,
                              Consumer<ControlAcceso.Permiso> navigate, Entry... entries) {
        boolean permitted = false;
        for (Entry entry : entries) if (ControlAcceso.tienePermiso(session, entry.permission())) permitted = true;
        if (!permitted) return;
        JLabel heading = new JLabel(title);
        heading.setFont(UiTheme.font(10, true));
        heading.setForeground(UiTheme.NAVY_MUTED);
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);
        heading.setBorder(BorderFactory.createEmptyBorder(21, 12, 8, 0));
        links.add(heading);
        for (Entry entry : entries) {
            if (!ControlAcceso.tienePermiso(session, entry.permission())) continue;
            links.add(item(entry.label(), entry.permission(), active == entry.permission(), () -> {
                ControlAcceso.exigirPermiso(session, entry.permission());
                navigate.accept(entry.permission());
            }));
        }
    }

    public static void setActive(JPanel sidebar, ControlAcceso.Permiso active) {
        if (sidebar == null) return;
        JScrollPane scroll = (JScrollPane) ((BorderLayout) sidebar.getLayout())
                .getLayoutComponent(BorderLayout.CENTER);
        JPanel links = (JPanel) scroll.getViewport().getView();
        for (Component component : links.getComponents()) {
            if (component instanceof JButton button) {
                boolean selected = button.getClientProperty("permission") == active;
                button.putClientProperty("selected", selected);
                button.setBackground(selected ? UiTheme.NAVY_SELECTED : UiTheme.NAVY);
                button.setBorder(navigationBorder(selected, button.isFocusOwner()));
                button.setFont(UiTheme.font(13, selected));
            }
        }
    }

    private static JButton item(String label, ControlAcceso.Permiso permission, boolean active, Runnable action) {
        JButton button = new JButton(label);
        button.putClientProperty("permission", permission);
        button.putClientProperty("selected", active);
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setFont(UiTheme.font(13, active));
        button.setForeground(Color.WHITE);
        button.setBackground(active ? UiTheme.NAVY_SELECTED : UiTheme.NAVY);
        button.setBorder(navigationBorder(active, false));
        button.setFocusPainted(false);
        button.setOpaque(true);
        button.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override public void focusGained(java.awt.event.FocusEvent event) {
                button.setBorder(navigationBorder(Boolean.TRUE.equals(button.getClientProperty("selected")), true));
            }
            @Override public void focusLost(java.awt.event.FocusEvent event) {
                button.setBorder(navigationBorder(Boolean.TRUE.equals(button.getClientProperty("selected")), false));
            }
        });
        button.addActionListener(event -> action.run());
        return button;
    }

    private static javax.swing.border.Border navigationBorder(boolean selected, boolean focused) {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(focused ? UiTheme.NAVY_MUTED : UiTheme.NAVY, 1, true),
                BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 4, 0, 0, selected ? UiTheme.ACCENT : UiTheme.NAVY),
                        BorderFactory.createEmptyBorder(9, 10, 9, 4)));
    }

    private record Entry(String label, ControlAcceso.Permiso permission) { }
}
