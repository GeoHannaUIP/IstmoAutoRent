package com.istmo.autorrent.view;

import com.istmo.autorrent.model.FiltroReporte;
import com.istmo.autorrent.model.ResultadoReporte;
import com.istmo.autorrent.model.SesionUsuario;
import com.istmo.autorrent.model.TipoReporte;
import com.istmo.autorrent.security.ControlAcceso;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

public final class ReporteView extends JPanel {
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("uuuu-MM-dd")
            .withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm")
            .withResolverStyle(ResolverStyle.STRICT);
    private final JComboBox<TipoReporte> tipo = new JComboBox<>();
    private final JComboBox<String> estadoAlquiler = new JComboBox<>(
            new String[]{"Todos los estados", "Reservado", "Activo", "Finalizado", "Cancelado"});
    private final JTextField alquilerDesde = new JTextField(12);
    private final JTextField alquilerHasta = new JTextField(12);
    private final JTextField alquilerPlaca = new JTextField(15);
    private final JTextField ventaDesde = new JTextField(12);
    private final JTextField ventaHasta = new JTextField(12);
    private final JTextField ventaPlaca = new JTextField(15);
    private final JTextField ventaCliente = new JTextField(18);
    private final JComboBox<String> modoDisponibilidad = new JComboBox<>(new String[]{"Hoy", "Rango"});
    private final JTextField disponibilidadInicio = new JTextField(18);
    private final JTextField disponibilidadFin = new JTextField(18);
    private final JComboBox<String> modoCostos = new JComboBox<>(new String[]{"Consulta general", "Rango"});
    private final JTextField costosDesde = new JTextField(12);
    private final JTextField costosHasta = new JTextField(12);
    private final JButton consultar = new JButton("Consultar");
    private final JButton limpiar = new JButton("Limpiar filtros");
    private final CardLayout filterLayout = new CardLayout();
    private final JPanel filterCards = new JPanel(filterLayout);
    private final CardLayout resultLayout = new CardLayout();
    private final JPanel resultCards = new JPanel(resultLayout);
    private final JLabel message = new JLabel("Selecciona los filtros y pulsa Consultar.", SwingConstants.CENTER);
    private final DefaultTableModel model = new DefaultTableModel() {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new JTable(model);

    public ReporteView(SesionUsuario sesion) {
        setLayout(new BorderLayout(0, UiTheme.SPACE));
        setBackground(UiTheme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(18, 22, 22, 22));
        for (TipoReporte reporte : TipoReporte.values())
            if (ControlAcceso.tienePermiso(sesion, reporte.permiso())) tipo.addItem(reporte);
        for (JTextField field : new JTextField[]{alquilerDesde, alquilerHasta, alquilerPlaca,
                ventaDesde, ventaHasta, ventaPlaca, ventaCliente, disponibilidadInicio,
                disponibilidadFin, costosDesde, costosHasta}) UiTheme.input(field);
        for (JComboBox<?> combo : new JComboBox<?>[]{tipo, estadoAlquiler, modoDisponibilidad, modoCostos})
            UiTheme.combo(combo);
        UiTheme.primary(consultar);
        UiTheme.secondary(limpiar);
        filterCards.setOpaque(false);
        filterCards.add(alquilerFilters(), TipoReporte.ALQUILERES.name());
        filterCards.add(ventaFilters(), TipoReporte.VENTAS.name());
        filterCards.add(disponibilidadFilters(), TipoReporte.DISPONIBILIDAD.name());
        filterCards.add(costosFilters(), TipoReporte.COSTOS_TALLER.name());
        JPanel filters = new JPanel(new BorderLayout(0, 14));
        filters.setBackground(UiTheme.SURFACE);
        filters.setBorder(UiTheme.cardBorder());
        JPanel top = new JPanel(new BorderLayout(10, 0));
        top.setOpaque(false);
        top.add(UiTheme.fieldGroup("Tipo de reporte", tipo), BorderLayout.CENTER);
        top.add(limpiar, BorderLayout.EAST);
        filters.add(top, BorderLayout.NORTH);
        filters.add(filterCards, BorderLayout.CENTER);
        add(filters, BorderLayout.NORTH);
        JPanel results = new JPanel(new BorderLayout(0, 12));
        results.setBackground(UiTheme.SURFACE);
        results.setBorder(UiTheme.cardBorder());
        JLabel heading = new JLabel("Resultados");
        heading.setFont(UiTheme.font(16, true));
        heading.setForeground(UiTheme.TEXT);
        results.add(heading, BorderLayout.NORTH);
        UiTheme.table(table);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(UiTheme.SURFACE);
        resultCards.add(scroll, "tabla");
        message.setFont(UiTheme.font(13, false));
        message.setForeground(UiTheme.MUTED);
        resultCards.add(message, "mensaje");
        results.add(resultCards, BorderLayout.CENTER);
        add(results, BorderLayout.CENTER);
        tipo.addActionListener(event -> cambiarTipo());
        modoDisponibilidad.addActionListener(event -> actualizarModos());
        modoCostos.addActionListener(event -> actualizarModos());
        limpiar.addActionListener(event -> limpiarFiltros());
        cambiarTipo();
        actualizarModos();
    }

    private JPanel alquilerFilters() {
        return row(new String[]{"Desde (AAAA-MM-DD)", "Hasta (AAAA-MM-DD)", "Placa", "Estado"},
                alquilerDesde, alquilerHasta, alquilerPlaca, estadoAlquiler);
    }

    private JPanel ventaFilters() {
        return row(new String[]{"Desde (AAAA-MM-DD)", "Hasta (AAAA-MM-DD)", "Placa", "Cliente"},
                ventaDesde, ventaHasta, ventaPlaca, ventaCliente);
    }

    private JPanel disponibilidadFilters() {
        return row(new String[]{"Consulta", "Inicio (AAAA-MM-DD HH:mm)", "Fin (AAAA-MM-DD HH:mm)"},
                modoDisponibilidad, disponibilidadInicio, disponibilidadFin);
    }

    private JPanel costosFilters() {
        return row(new String[]{"Consulta", "Desde (AAAA-MM-DD)", "Hasta (AAAA-MM-DD)"},
                modoCostos, costosDesde, costosHasta);
    }

    private JPanel row(String[] labels, JComponent... fields) {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setOpaque(false);
        GridBagConstraints cell = new GridBagConstraints();
        cell.gridy = 0;
        cell.fill = GridBagConstraints.HORIZONTAL;
        cell.insets = new Insets(0, 0, 0, 10);
        for (int index = 0; index < fields.length; index++) {
            cell.gridx = index;
            cell.weightx = index == fields.length - 1 ? 1 : 0.8;
            cell.insets = new Insets(0, 0, 0, index == fields.length - 1 ? 0 : 10);
            panel.add(UiTheme.fieldGroup(labels[index], fields[index]), cell);
        }
        return panel;
    }

    private void cambiarTipo() {
        TipoReporte selected = (TipoReporte) tipo.getSelectedItem();
        if (selected != null) filterLayout.show(filterCards, selected.name());
        mostrarMensaje("Selecciona los filtros y pulsa Consultar.", false);
    }

    private void actualizarModos() {
        boolean disponibilidadRango = modoDisponibilidad.getSelectedIndex() == 1;
        disponibilidadInicio.setEnabled(disponibilidadRango);
        disponibilidadFin.setEnabled(disponibilidadRango);
        boolean costosRango = modoCostos.getSelectedIndex() == 1;
        costosDesde.setEnabled(costosRango);
        costosHasta.setEnabled(costosRango);
    }

    private void limpiarFiltros() {
        for (JTextField field : new JTextField[]{alquilerDesde, alquilerHasta, alquilerPlaca,
                ventaDesde, ventaHasta, ventaPlaca, ventaCliente, disponibilidadInicio,
                disponibilidadFin, costosDesde, costosHasta}) field.setText("");
        estadoAlquiler.setSelectedIndex(0);
        modoDisponibilidad.setSelectedIndex(0);
        modoCostos.setSelectedIndex(0);
        cambiarTipo();
    }

    public FiltroReporte leerFiltros() {
        TipoReporte selected = (TipoReporte) tipo.getSelectedItem();
        if (selected == null) throw new IllegalArgumentException("No hay reportes disponibles para este rol.");
        return switch (selected) {
            case ALQUILERES -> new FiltroReporte(selected, alquilerPlaca.getText().trim(), "",
                    estadoAlquiler.getSelectedIndex() == 0 ? "" :
                            new String[]{"reservado", "activo", "finalizado", "cancelado"}[
                                    estadoAlquiler.getSelectedIndex() - 1],
                    fecha(alquilerDesde), fecha(alquilerHasta), null, null, false);
            case VENTAS -> new FiltroReporte(selected, ventaPlaca.getText().trim(),
                    ventaCliente.getText().trim(), "", fecha(ventaDesde), fecha(ventaHasta), null, null, false);
            case DISPONIBILIDAD -> new FiltroReporte(selected, "", "", "", null, null,
                    modoDisponibilidad.getSelectedIndex() == 1 ? fechaHora(disponibilidadInicio) : null,
                    modoDisponibilidad.getSelectedIndex() == 1 ? fechaHora(disponibilidadFin) : null,
                    modoDisponibilidad.getSelectedIndex() == 1);
            case COSTOS_TALLER -> new FiltroReporte(selected, "", "", "",
                    modoCostos.getSelectedIndex() == 1 ? fecha(costosDesde) : null,
                    modoCostos.getSelectedIndex() == 1 ? fecha(costosHasta) : null,
                    null, null, modoCostos.getSelectedIndex() == 1);
        };
    }

    private LocalDate fecha(JTextField field) {
        if (field.getText().isBlank()) return null;
        try { return LocalDate.parse(field.getText().trim(), FECHA); }
        catch (DateTimeParseException exception) {
            throw new IllegalArgumentException("Usa fechas con formato AAAA-MM-DD.");
        }
    }

    private LocalDateTime fechaHora(JTextField field) {
        if (field.getText().isBlank()) return null;
        try { return LocalDateTime.parse(field.getText().trim(), FECHA_HORA); }
        catch (DateTimeParseException exception) {
            throw new IllegalArgumentException("Usa fecha y hora con formato AAAA-MM-DD HH:mm.");
        }
    }

    public void mostrarResultado(ResultadoReporte result) {
        if (result.filas().isEmpty()) {
            mostrarMensaje("No se encontraron resultados para los filtros seleccionados", false);
            return;
        }
        model.setDataVector(result.filas().toArray(new String[0][]), result.columnas());
        UiTheme.table(table, result.importes());
        for (int column : result.estados())
            table.getColumnModel().getColumn(column).setCellRenderer(UiTheme.statusRenderer());
        for (int index = 0; index < result.columnas().length; index++) {
            String heading = result.columnas()[index];
            int width = heading.contains("Fecha") || heading.equals("Inicio") || heading.equals("Fin")
                    || heading.equals("Apertura") ? 160
                    : heading.contains("Cliente") || heading.contains("Vehículo") || heading.contains("Empleado")
                    ? 210 : heading.contains("Costo") ? 190 : heading.equals("Placa") ? 120 : 135;
            table.getColumnModel().getColumn(index).setPreferredWidth(width);
        }
        resultLayout.show(resultCards, "tabla");
    }

    public void mostrarMensaje(String text, boolean error) {
        message.setText(text);
        message.setForeground(error ? UiTheme.ERROR : UiTheme.MUTED);
        resultLayout.show(resultCards, "mensaje");
    }

    public void ocupado(boolean busy) {
        consultar.setEnabled(!busy);
        limpiar.setEnabled(!busy);
        for (JComboBox<?> combo : new JComboBox<?>[]{tipo, estadoAlquiler, modoDisponibilidad, modoCostos})
            combo.setEnabled(!busy);
        for (JTextField field : new JTextField[]{alquilerDesde, alquilerHasta, alquilerPlaca,
                ventaDesde, ventaHasta, ventaPlaca, ventaCliente, disponibilidadInicio,
                disponibilidadFin, costosDesde, costosHasta}) field.setEnabled(!busy);
        if (!busy) actualizarModos();
    }
    public JButton consultarButton() { return consultar; }
}
