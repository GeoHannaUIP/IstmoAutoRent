package com.istmo.autorrent.view;

import com.istmo.autorrent.model.SesionUsuario;
import com.istmo.autorrent.security.ControlAcceso;
import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.function.Consumer;

public final class AplicacionView extends JFrame {
    private static final String ACCESO = "acceso";
    private static final String SESION = "sesion";
    private final JPanel screens = new JPanel(new CardLayout());
    private final JPanel access = new JPanel(new BorderLayout());
    private final JPanel authenticated = new JPanel(new BorderLayout());
    private final JPanel workspace = new JPanel(new BorderLayout());
    private final JPanel modules = new JPanel(new CardLayout());
    private final JLabel title = new JLabel("Inicio");
    private final JLabel date = new JLabel();
    private final JPanel headerRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
    private final JButton logout = new JButton("Cerrar sesión");
    private JPanel sidebar;

    public AplicacionView() {
        super("Istmo AutoRent");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1240, 800);
        setMinimumSize(new Dimension(900, 620));
        setLocationRelativeTo(null);
        access.setBackground(UiTheme.BACKGROUND);
        authenticated.setBackground(UiTheme.BACKGROUND);
        title.setFont(UiTheme.font(27, true));
        title.setForeground(UiTheme.TEXT);
        date.setFont(UiTheme.font(13, false));
        date.setForeground(UiTheme.MUTED);
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(UiTheme.BACKGROUND);
        header.setBorder(BorderFactory.createEmptyBorder(22, 22, 4, 22));
        header.add(title, BorderLayout.WEST);
        headerRight.setOpaque(false);
        headerRight.add(date);
        header.add(headerRight, BorderLayout.EAST);
        workspace.setBackground(UiTheme.BACKGROUND);
        workspace.add(header, BorderLayout.NORTH);
        modules.setBackground(UiTheme.BACKGROUND);
        workspace.add(modules, BorderLayout.CENTER);
        authenticated.add(workspace, BorderLayout.CENTER);
        screens.add(access, ACCESO);
        screens.add(authenticated, SESION);
        setContentPane(screens);
    }

    public void mostrarAcceso(JPanel panel) {
        modules.removeAll();
        if (sidebar != null) authenticated.remove(sidebar);
        sidebar = null;
        title.setText("Inicio");
        date.setText("");
        access.removeAll();
        access.add(panel, BorderLayout.CENTER);
        ((CardLayout) screens.getLayout()).show(screens, ACCESO);
        access.revalidate();
        access.repaint();
    }

    public void iniciarSesion(SesionUsuario session, Consumer<ControlAcceso.Permiso> navigate,
                              Runnable home, Runnable logoutAction) {
        modules.removeAll();
        if (sidebar != null) authenticated.remove(sidebar);
        for (var listener : logout.getActionListeners()) logout.removeActionListener(listener);
        logout.addActionListener(event -> logoutAction.run());
        sidebar = AppShell.sidebar(session, null, navigate, home, logout);
        authenticated.add(sidebar, BorderLayout.WEST);
        ((CardLayout) screens.getLayout()).show(screens, SESION);
        authenticated.revalidate();
        authenticated.repaint();
    }

    public void mostrarModulo(String key, String heading, JPanel panel, ControlAcceso.Permiso active) {
        mostrarModulo(key, heading, panel, active, null);
    }

    public void mostrarModulo(String key, String heading, JPanel panel, ControlAcceso.Permiso active,
                              JButton primaryAction) {
        if (panel.getParent() != modules) {
            UiTheme.styleModule(panel);
            modules.add(panel, key);
        }
        title.setText(heading);
        headerRight.removeAll();
        if (active == null) {
            date.setText(LocalDate.now().format(DateTimeFormatter.ofPattern("d 'de' MMMM 'de' uuuu", Locale.of("es"))));
            headerRight.add(date);
        } else {
            date.setText("");
        }
        if (primaryAction != null) headerRight.add(primaryAction);
        headerRight.revalidate();
        headerRight.repaint();
        AppShell.setActive(sidebar, active);
        ((CardLayout) modules.getLayout()).show(modules, key);
    }
}
