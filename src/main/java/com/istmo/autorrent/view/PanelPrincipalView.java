package com.istmo.autorrent.view;

import com.istmo.autorrent.model.ResumenInicio;
import com.istmo.autorrent.model.SesionUsuario;
import com.istmo.autorrent.security.ControlAcceso;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.format.DateTimeFormatter;

public final class PanelPrincipalView extends JPanel {
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm");
    private final JButton newReservation = new JButton("Nueva reserva");
    private final JButton refresh = new JButton("Actualizar");
    private final JButton viewPending;
    private final JPanel metrics = new JPanel(new GridLayout(1, 0, UiTheme.SPACE, 0));
    private final DefaultTableModel pendingModel;
    private final JTable pendingTable;
    private final JPanel pendingContent = new JPanel(new CardLayout());
    private final JLabel empty = new JLabel("", SwingConstants.CENTER);
    private final boolean workshopOnly;
    private final SesionUsuario session;

    public PanelPrincipalView(SesionUsuario session) {
        setLayout(new BorderLayout());
        setBackground(UiTheme.BACKGROUND);
        this.session = session;
        workshopOnly = !ControlAcceso.tienePermiso(session, ControlAcceso.Permiso.ALQUILERES);
        viewPending = new JButton(workshopOnly ? "Ver órdenes" : "Ver alquileres");
        pendingModel = new DefaultTableModel(workshopOnly
                ? new Object[]{"Placa", "Vehículo", "Apertura", "Estado"}
                : new Object[]{"Placa", "Cliente", "Devolución prevista"}, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        pendingTable = new JTable(pendingModel);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UiTheme.BACKGROUND);
        JPanel page = new JPanel(new BorderLayout(0, 22));
        page.setBackground(UiTheme.BACKGROUND);
        page.setBorder(BorderFactory.createEmptyBorder(18, 22, 22, 22));

        JPanel top = new JPanel(new BorderLayout(0, 22));
        top.setOpaque(false);
        JPanel heading = new JPanel(new BorderLayout());
        heading.setOpaque(false);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        UiTheme.secondary(refresh);
        actions.add(refresh);
        if (ControlAcceso.tienePermiso(session, ControlAcceso.Permiso.ALQUILERES)) {
            UiTheme.primary(newReservation);
            actions.add(newReservation);
        }
        heading.add(actions, BorderLayout.EAST);
        top.add(heading, BorderLayout.NORTH);
        metrics.setOpaque(false);
        metrics.setPreferredSize(new Dimension(0, 128));
        top.add(metrics, BorderLayout.SOUTH);
        page.add(top, BorderLayout.NORTH);

        JPanel pending = new JPanel(new BorderLayout(0, 16));
        pending.setBackground(UiTheme.SURFACE);
        pending.setBorder(UiTheme.cardBorder());
        JPanel sectionHeader = new JPanel(new BorderLayout());
        sectionHeader.setOpaque(false);
        JLabel sectionTitle = new JLabel(workshopOnly ? "Órdenes en curso" : "Próximas devoluciones");
        sectionTitle.setFont(UiTheme.font(17, true));
        sectionTitle.setForeground(UiTheme.TEXT);
        sectionHeader.add(sectionTitle, BorderLayout.WEST);
        UiTheme.secondary(viewPending);
        sectionHeader.add(viewPending, BorderLayout.EAST);
        pending.add(sectionHeader, BorderLayout.NORTH);
        UiTheme.table(pendingTable);
        pendingContent.setOpaque(false);
        pendingContent.add(new JScrollPane(pendingTable), "table");
        empty.setFont(UiTheme.font(13, false));
        empty.setForeground(UiTheme.MUTED);
        pendingContent.add(empty, "empty");
        pending.add(pendingContent, BorderLayout.CENTER);
        page.add(pending, BorderLayout.CENTER);
        root.add(page, BorderLayout.CENTER);
        add(root, BorderLayout.CENTER);
        setLoading();
    }

    public void setLoading() {
        metrics.removeAll();
        if (ControlAcceso.tienePermiso(session, ControlAcceso.Permiso.VEHICULOS))
            metrics.add(metric("Disponibles hoy", "—", "Aptos durante el día"));
        if (ControlAcceso.tienePermiso(session, ControlAcceso.Permiso.ALQUILERES))
            metrics.add(metric("Alquileres activos", "—", "En curso"));
        if (ControlAcceso.tienePermiso(session, ControlAcceso.Permiso.ORDENES_TRABAJO))
            metrics.add(metric("Órdenes abiertas", "—", "Abiertas o en proceso"));
        empty.setText("Cargando datos...");
        ((CardLayout) pendingContent.getLayout()).show(pendingContent, "empty");
        metrics.revalidate(); metrics.repaint();
    }

    public void setResumen(ResumenInicio resumen) {
        metrics.removeAll();
        if (resumen.disponiblesHoy() != null)
            metrics.add(metric("Disponibles hoy", resumen.disponiblesHoy().toString(), "Aptos durante el día"));
        if (resumen.alquileresActivos() != null)
            metrics.add(metric("Alquileres activos", resumen.alquileresActivos().toString(), "En curso"));
        if (resumen.ordenesAbiertas() != null)
            metrics.add(metric("Órdenes abiertas", resumen.ordenesAbiertas().toString(), "Abiertas o en proceso"));
        metrics.revalidate(); metrics.repaint();
        pendingModel.setRowCount(0);
        for (ResumenInicio.Pendiente item : resumen.pendientes()) {
            if (workshopOnly) pendingModel.addRow(new Object[]{item.placa(), item.referencia(),
                    item.fecha().format(FECHA_HORA), item.estado()});
            else pendingModel.addRow(new Object[]{item.placa(), item.referencia(), item.fecha().format(FECHA_HORA)});
        }
        if (resumen.pendientes().isEmpty())
            empty.setText(workshopOnly ? "No hay órdenes en curso." : "No hay próximas devoluciones.");
        ((CardLayout) pendingContent.getLayout()).show(pendingContent,
                resumen.pendientes().isEmpty() ? "empty" : "table");
    }

    public void setError() {
        metrics.removeAll(); metrics.revalidate(); metrics.repaint();
        empty.setText("No se pudo cargar Inicio. Comprueba la conexión y pulsa Actualizar.");
        ((CardLayout) pendingContent.getLayout()).show(pendingContent, "empty");
    }

    private JPanel metric(String label, String value, String caption) {
        JPanel card = new JPanel(new BorderLayout(0, 8));
        card.setBackground(UiTheme.SURFACE);
        card.setBorder(UiTheme.cardBorder());
        JLabel heading = new JLabel(label);
        heading.setForeground(UiTheme.MUTED);
        heading.setFont(UiTheme.font(12, true));
        JLabel number = new JLabel(value);
        number.setForeground(UiTheme.TEXT);
        number.setFont(UiTheme.font(30, true));
        JLabel note = new JLabel(caption);
        note.setForeground(UiTheme.MUTED);
        note.setFont(UiTheme.font(11, false));
        card.add(heading, BorderLayout.NORTH);
        card.add(number, BorderLayout.CENTER);
        card.add(note, BorderLayout.SOUTH);
        return card;
    }

    public JButton newReservationButton() { return newReservation; }
    public JButton viewPendingButton() { return viewPending; }
    public JButton refreshButton() { return refresh; }
}
