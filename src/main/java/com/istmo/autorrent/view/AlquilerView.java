package com.istmo.autorrent.view;

import com.istmo.autorrent.model.Alquiler;
import com.istmo.autorrent.model.ClienteOpcion;
import com.istmo.autorrent.model.EstadoAlquiler;
import com.istmo.autorrent.model.VehiculoOpcion;

import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class AlquilerView extends JPanel {
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm")
            .withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter FECHA_VISIBLE = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm");
    private final JTextField filtro = new JTextField(20);
    private final JTextField desde = new JTextField(10);
    private final JTextField hasta = new JTextField(10);
    private final JComboBox<Object> estadoFiltro = new JComboBox<>();
    private final JButton buscar = new JButton("Buscar");
    private final JButton actualizar = new JButton("Actualizar");
    private final JButton nuevo = new JButton("Nueva reserva");
    private final JButton guardar = new JButton("Guardar");
    private final JButton editar = new JButton("Editar");
    private final JButton cancelar = new JButton("Cancelar reserva");
    private final JButton activar = new JButton("Marcar activo");
    private final JButton finalizar = new JButton("Finalizar");
    private final JButton limpiar = new JButton("Volver a alquileres");
    private final JButton disponibles = new JButton("Ver disponibles");
    private final JButton verDetalle = new JButton("Ver detalle");
    private final JButton volverDetalle = new JButton("Volver a alquileres");
    private final JPanel cards = new JPanel(new CardLayout());
    private final JLabel formTitle = new JLabel("Nueva reserva");
    private final JLabel[] detailValues = new JLabel[11];
    private final JComboBox<ClienteOpcion> cliente = new JComboBox<>();
    private final JComboBox<VehiculoOpcion> vehiculo = new JComboBox<>();
    private final FechaHoraSelector inicio = new FechaHoraSelector();
    private final FechaHoraSelector fin = new FechaHoraSelector();
    private final JLabel disponibilidadAviso = new JLabel("Selecciona el periodo para consultar vehículos.");
    private final JTextField tarifa = new JTextField(12);
    private final JTextField deposito = new JTextField(12);
    private final JTextField kmSalida = new JTextField(12);
    private final JLabel estadoActual = new JLabel("—");
    private final AlquilerTableModel tableModel = new AlquilerTableModel();
    private final JTable table = new JTable(tableModel);
    private boolean editando;
    private boolean compactFilters;
    private boolean actualizandoPeriodo;

    public AlquilerView() {
        setLayout(new BorderLayout());
        setBackground(UiTheme.BACKGROUND);
        styleControls();
        desde.setToolTipText("AAAA-MM-DD");
        hasta.setToolTipText("AAAA-MM-DD");
        estadoFiltro.addItem("Todos los estados");
        for (EstadoAlquiler estado : EstadoAlquiler.values()) estadoFiltro.addItem(estado);
        cards.setBackground(UiTheme.BACKGROUND);
        cards.add(buildList(), "lista");
        cards.add(buildDetail(), "detalle");
        cards.add(buildForm(), "formulario");
        add(cards, BorderLayout.CENTER);

        table.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) verDetalle.setEnabled(selectedAlquiler() != null);
        });
        verDetalle.setEnabled(false);
        volverDetalle.addActionListener(event -> showList());
        clearForm();
    }

    private void styleControls() {
        for (JButton button : new JButton[]{actualizar, verDetalle, volverDetalle, editar, cancelar,
                activar, finalizar, limpiar, disponibles}) UiTheme.secondary(button);
        for (JButton button : new JButton[]{nuevo, guardar}) UiTheme.primary(button);
        UiTheme.secondary(buscar);
        for (JTextField field : new JTextField[]{filtro, desde, hasta, tarifa, deposito, kmSalida})
            UiTheme.input(field);
        for (JTextField field : new JTextField[]{filtro, desde, hasta}) {
            Dimension size = field.getPreferredSize();
            field.setPreferredSize(new Dimension(size.width, UiTheme.CONTROL_HEIGHT));
        }
        for (JComboBox<?> combo : new JComboBox<?>[]{estadoFiltro, cliente, vehiculo}) UiTheme.combo(combo);
        estadoFiltro.setPreferredSize(new Dimension(175, UiTheme.CONTROL_HEIGHT));
    }

    private JPanel buildList() {
        JPanel list = new JPanel(new BorderLayout(0, UiTheme.SPACE));
        list.setBackground(UiTheme.BACKGROUND);
        list.setBorder(BorderFactory.createEmptyBorder(18, 22, 22, 22));

        JPanel filters = new JPanel(new GridBagLayout());
        filters.setBackground(UiTheme.SURFACE);
        filters.setBorder(UiTheme.cardBorder());
        layoutFilters(filters, false);
        list.addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override public void componentResized(java.awt.event.ComponentEvent event) {
                boolean compact = list.getWidth() < 850;
                if (compact != compactFilters) {
                    compactFilters = compact;
                    layoutFilters(filters, compact);
                }
            }
        });
        list.add(filters, BorderLayout.NORTH);

        JPanel tableCard = new JPanel(new BorderLayout(0, 12));
        tableCard.setBackground(UiTheme.SURFACE);
        tableCard.setBorder(UiTheme.cardBorder());
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        TableRowSorter<AlquilerTableModel> sorter = new TableRowSorter<>(tableModel);
        sorter.setComparator(2, Comparator.comparing(value -> LocalDateTime.parse((String) value, FECHA_VISIBLE)));
        sorter.setComparator(3, Comparator.comparing(value -> LocalDateTime.parse((String) value, FECHA_VISIBLE)));
        sorter.setComparator(4, Comparator.comparing(value -> new BigDecimal((String) value)));
        table.setRowSorter(sorter);
        UiTheme.table(table, 4);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        table.getColumnModel().getColumn(0).setPreferredWidth(110);
        table.getColumnModel().getColumn(1).setPreferredWidth(240);
        table.getColumnModel().getColumn(2).setPreferredWidth(170);
        table.getColumnModel().getColumn(3).setPreferredWidth(170);
        table.getColumnModel().getColumn(4).setPreferredWidth(115);
        table.getColumnModel().getColumn(5).setPreferredWidth(115);
        table.getColumnModel().getColumn(5).setCellRenderer(UiTheme.statusRenderer());
        tableCard.add(new JScrollPane(table), BorderLayout.CENTER);
        JPanel tableFooter = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        tableFooter.setOpaque(false);
        tableFooter.add(verDetalle);
        tableCard.add(tableFooter, BorderLayout.SOUTH);
        list.add(tableCard, BorderLayout.CENTER);
        return list;
    }

    private void layoutFilters(JPanel filters, boolean compact) {
        filters.removeAll();
        GridBagConstraints cell = new GridBagConstraints();
        cell.gridy = 0;
        cell.fill = GridBagConstraints.HORIZONTAL;
        cell.anchor = GridBagConstraints.SOUTH;
        cell.insets = new Insets(0, 0, 0, 10);
        if (compact) cell.gridwidth = 2;
        addFilter(filters, cell, 0, 2, "Placa o cliente", filtro);
        if (compact) {
            addFilter(filters, cell, 2, 1, "Estado", estadoFiltro);
            cell.gridy = 1;
            cell.gridwidth = 1;
            cell.insets = new Insets(12, 0, 0, 10);
            addFilter(filters, cell, 0, 1, "Desde (AAAA-MM-DD)", desde);
            addFilter(filters, cell, 1, 1, "Hasta (AAAA-MM-DD)", hasta);
            cell.gridx = 2;
        } else {
            addFilter(filters, cell, 1, 1, "Desde (AAAA-MM-DD)", desde);
            addFilter(filters, cell, 2, 1, "Hasta (AAAA-MM-DD)", hasta);
            addFilter(filters, cell, 3, 1, "Estado", estadoFiltro);
            cell.gridx = 4;
        }
        cell.weightx = 0;
        filters.add(buscar, cell);
        cell.gridx = compact ? 3 : 5;
        cell.insets = new Insets(compact ? 12 : 0, 0, 0, 0);
        filters.add(actualizar, cell);
        filters.revalidate();
        filters.repaint();
    }

    private void addFilter(JPanel row, GridBagConstraints cell, int column, double weight,
                           String label, JComponent field) {
        JPanel group = new JPanel(new BorderLayout(0, 6));
        group.setOpaque(false);
        JLabel caption = new JLabel(label);
        caption.setFont(UiTheme.font(12, true));
        caption.setForeground(UiTheme.MUTED);
        group.add(caption, BorderLayout.NORTH);
        group.add(field, BorderLayout.CENTER);
        cell.gridx = column;
        cell.weightx = weight;
        row.add(group, cell);
    }

    private JPanel buildDetail() {
        JPanel detail = new JPanel(new BorderLayout(0, UiTheme.SPACE));
        detail.setBackground(UiTheme.BACKGROUND);
        detail.setBorder(BorderFactory.createEmptyBorder(18, 22, 22, 22));
        JPanel card = new JPanel(new BorderLayout(0, 20));
        card.setBackground(UiTheme.SURFACE);
        card.setBorder(UiTheme.cardBorder());
        JLabel heading = new JLabel("Ficha del alquiler");
        heading.setFont(UiTheme.font(20, true));
        heading.setForeground(UiTheme.TEXT);
        card.add(heading, BorderLayout.NORTH);
        JPanel fields = new JPanel(new GridLayout(0, 2, 12, 13));
        fields.setOpaque(false);
        String[] labels = {"N.º de alquiler", "Placa", "Cliente", "Inicio", "Fin", "Tarifa diaria",
                "Depósito", "Kilometraje de salida", "Devolución real", "Kilometraje de entrada", "Estado"};
        for (int index = 0; index < labels.length; index++) {
            JLabel caption = new JLabel(labels[index]);
            caption.setFont(UiTheme.font(13, false));
            caption.setForeground(UiTheme.MUTED);
            fields.add(caption);
            detailValues[index] = new JLabel("—");
            detailValues[index].setFont(UiTheme.font(14, true));
            fields.add(detailValues[index]);
        }
        card.add(UiTheme.formScroll(fields), BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(editar);
        actions.add(cancelar);
        actions.add(activar);
        actions.add(finalizar);
        card.add(actions, BorderLayout.SOUTH);
        detail.add(volverDetalle, BorderLayout.NORTH);
        detail.add(card, BorderLayout.CENTER);
        return detail;
    }

    private JPanel buildForm() {
        JPanel formPage = new JPanel(new BorderLayout(0, UiTheme.SPACE));
        formPage.setBackground(UiTheme.BACKGROUND);
        formPage.setBorder(BorderFactory.createEmptyBorder(18, 22, 22, 22));
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        formTitle.setFont(UiTheme.font(20, true));
        formTitle.setForeground(UiTheme.TEXT);
        top.add(formTitle, BorderLayout.WEST);
        top.add(limpiar, BorderLayout.EAST);
        formPage.add(top, BorderLayout.NORTH);
        JPanel card = new JPanel(new BorderLayout(0, 20));
        card.setBackground(UiTheme.SURFACE);
        card.setBorder(UiTheme.cardBorder());
        JPanel fields = new JPanel(new GridLayout(0, 2, 12, 14));
        fields.setOpaque(false);
        addField(fields, "Cliente *", cliente);
        JPanel vehiculoGroup = new JPanel(new BorderLayout(0, 5));
        vehiculoGroup.setOpaque(false);
        vehiculoGroup.add(vehiculo, BorderLayout.NORTH);
        disponibilidadAviso.setFont(UiTheme.font(11, false));
        disponibilidadAviso.setForeground(UiTheme.MUTED);
        vehiculoGroup.add(disponibilidadAviso, BorderLayout.SOUTH);
        addField(fields, "Vehículo apto *", vehiculoGroup);
        addField(fields, "Inicio *", inicio);
        addField(fields, "Fin *", fin);
        addField(fields, "Tarifa diaria *", tarifa);
        addField(fields, "Depósito *", deposito);
        addField(fields, "Kilometraje salida *", kmSalida);
        addField(fields, "Estado", estadoActual);
        card.add(UiTheme.formScroll(fields), BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(disponibles);
        actions.add(guardar);
        card.add(actions, BorderLayout.SOUTH);
        formPage.add(card, BorderLayout.CENTER);
        return formPage;
    }

    private void addField(JPanel panel, String label, JComponent component) {
        panel.add(UiTheme.fieldGroup(label, component));
    }

    public void setClientes(List<ClienteOpcion> clientes) {
        cliente.removeAllItems();
        clientes.forEach(cliente::addItem);
        clearForm();
    }

    public void setDisponibles(List<VehiculoOpcion> disponibles, int preferido) {
        vehiculo.removeAllItems();
        disponibles.forEach(vehiculo::addItem);
        disponibilidadAviso.setText(disponibles.isEmpty() ? "No hay vehículos aptos para este periodo."
                : disponibles.size() == 1 ? "1 vehículo apto para este periodo."
                : disponibles.size() + " vehículos aptos para este periodo.");
        for (int index = 0; index < vehiculo.getItemCount(); index++) {
            if (vehiculo.getItemAt(index).id() == preferido) {
                vehiculo.setSelectedIndex(index);
                return;
            }
        }
    }

    public void setAlquileres(List<Alquiler> alquileres) {
        table.clearSelection();
        tableModel.setAlquileres(alquileres);
        verDetalle.setEnabled(false);
    }
    public Alquiler selectedAlquiler() {
        int row = table.getSelectedRow();
        return row < 0 ? null : tableModel.getAlquiler(table.convertRowIndexToModel(row));
    }
    public void showAlquiler(Alquiler alquiler) {
        editando = false;
        selectCliente(alquiler.idCliente());
        actualizandoPeriodo = true;
        inicio.valor(alquiler.fechaInicio());
        fin.valor(alquiler.fechaFin());
        actualizandoPeriodo = false;
        vehiculo.removeAllItems();
        vehiculo.addItem(new VehiculoOpcion(alquiler.idVehiculo(), alquiler.placa(), "Vehículo de la reserva"));
        tarifa.setText(alquiler.tarifaDiaria().toPlainString());
        deposito.setText(alquiler.deposito().toPlainString());
        kmSalida.setText(Long.toString(alquiler.kilometrajeSalida()));
        estadoActual.setText(alquiler.estado().etiqueta());
        setFormEditable(false);
        botonesSeleccion(alquiler.estado());
    }

    public void showDetail() {
        Alquiler alquiler = selectedAlquiler();
        if (alquiler == null) return;
        showAlquiler(alquiler);
        String[] values = {Integer.toString(alquiler.idAlquiler()), alquiler.placa(), alquiler.nombreCliente(),
                FECHA_VISIBLE.format(alquiler.fechaInicio()), FECHA_VISIBLE.format(alquiler.fechaFin()),
                alquiler.tarifaDiaria().toPlainString(), alquiler.deposito().toPlainString(),
                Long.toString(alquiler.kilometrajeSalida()),
                alquiler.fechaDevolucionReal() == null ? "—" : FECHA_VISIBLE.format(alquiler.fechaDevolucionReal()),
                alquiler.kilometrajeEntrada() == null ? "—" : alquiler.kilometrajeEntrada().toString(),
                alquiler.estado().etiqueta()};
        for (int index = 0; index < values.length; index++) detailValues[index].setText(values[index]);
        detailValues[10].setForeground(alquiler.estado() == EstadoAlquiler.FINALIZADO
                ? UiTheme.ACCENT : UiTheme.TEXT);
        ((CardLayout) cards.getLayout()).show(cards, "detalle");
    }

    public void showList() {
        clearForm();
        ((CardLayout) cards.getLayout()).show(cards, "lista");
    }

    private void selectCliente(int id) {
        for (int index = 0; index < cliente.getItemCount(); index++) {
            if (cliente.getItemAt(index).id() == id) { cliente.setSelectedIndex(index); return; }
        }
    }

    public void startNew() {
        clearForm();
        editando = true;
        LocalDateTime proximoInicio = LocalDateTime.now().withMinute(0).withSecond(0).withNano(0).plusHours(1);
        actualizandoPeriodo = true;
        inicio.valor(proximoInicio);
        fin.valor(proximoInicio.plusDays(1));
        actualizandoPeriodo = false;
        formTitle.setText("Nueva reserva");
        estadoActual.setText(EstadoAlquiler.RESERVADO.etiqueta());
        setFormEditable(true);
        guardar.setEnabled(true);
        disponibles.setEnabled(true);
        ((CardLayout) cards.getLayout()).show(cards, "formulario");
        inicio.requestFocusInWindow();
    }

    public void startEdit() {
        Alquiler selected = selectedAlquiler();
        if (selected == null || selected.estado() != EstadoAlquiler.RESERVADO) return;
        showAlquiler(selected);
        editando = true;
        formTitle.setText("Editar reserva");
        setFormEditable(true);
        guardar.setEnabled(true);
        editar.setEnabled(false);
        disponibles.setEnabled(true);
        ((CardLayout) cards.getLayout()).show(cards, "formulario");
    }

    public void clearForm() {
        editando = false;
        table.clearSelection();
        vehiculo.removeAllItems();
        tarifa.setText("");
        deposito.setText(""); kmSalida.setText(""); estadoActual.setText("—");
        disponibilidadAviso.setText("Selecciona el periodo para consultar vehículos.");
        if (cliente.getItemCount() > 0) cliente.setSelectedIndex(0);
        setFormEditable(false);
        guardar.setEnabled(false); editar.setEnabled(false);
        cancelar.setEnabled(false); activar.setEnabled(false); finalizar.setEnabled(false);
        disponibles.setEnabled(false);
    }

    private void setFormEditable(boolean enabled) {
        cliente.setEnabled(enabled); vehiculo.setEnabled(enabled);
        inicio.editable(enabled); fin.editable(enabled);
        tarifa.setEditable(enabled); deposito.setEditable(enabled); kmSalida.setEditable(enabled);
    }

    private void botonesSeleccion(EstadoAlquiler estado) {
        boolean reservado = estado == EstadoAlquiler.RESERVADO;
        editar.setVisible(reservado); cancelar.setVisible(reservado);
        activar.setVisible(reservado); finalizar.setVisible(estado == EstadoAlquiler.ACTIVO);
        editar.setEnabled(reservado); cancelar.setEnabled(reservado);
        activar.setEnabled(reservado); finalizar.setEnabled(estado == EstadoAlquiler.ACTIVO);
        guardar.setEnabled(false); disponibles.setEnabled(false);
    }

    public Alquiler readReserva() {
        Alquiler selected = selectedAlquiler();
        ClienteOpcion selectedCliente = (ClienteOpcion) cliente.getSelectedItem();
        VehiculoOpcion selectedVehiculo = (VehiculoOpcion) vehiculo.getSelectedItem();
        return new Alquiler(selected == null ? 0 : selected.idAlquiler(),
                selectedVehiculo == null ? 0 : selectedVehiculo.id(),
                selectedCliente == null ? 0 : selectedCliente.id(), 0,
                inicio.valor(), fin.valor(), null,
                parseImporte(tarifa.getText(), "tarifa diaria"), parseImporte(deposito.getText(), "depósito"),
                parseKilometraje(kmSalida.getText()), null, EstadoAlquiler.RESERVADO, null, null);
    }

    public Periodo readPeriodo() {
        return new Periodo(inicio.valor(), fin.valor());
    }

    public Filtros readFiltros() {
        LocalDate start = parseFecha(desde.getText());
        LocalDate end = parseFecha(hasta.getText());
        Object selectedEstado = estadoFiltro.getSelectedItem();
        return new Filtros(filtro.getText().trim(), start, end,
                selectedEstado instanceof EstadoAlquiler estado ? estado : null);
    }

    public Devolucion pedirDevolucion() {
        JTextField fecha = new JTextField(FECHA_HORA.format(LocalDateTime.now()), 17);
        Alquiler selected = selectedAlquiler();
        JTextField kilometraje = new JTextField(selected == null ? "" : Long.toString(selected.kilometrajeSalida()), 12);
        JPanel panel = new JPanel(new GridLayout(0, 1, 6, 6));
        panel.add(new JLabel("Fecha y hora real de devolución (AAAA-MM-DD HH:mm)")); panel.add(fecha);
        panel.add(new JLabel("Kilometraje de entrada")); panel.add(kilometraje);
        int response = JOptionPane.showConfirmDialog(this, panel, "Finalizar alquiler",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE);
        return response == JOptionPane.OK_OPTION ? new Devolucion(parseFechaHora(fecha.getText()),
                parseKilometraje(kilometraje.getText())) : null;
    }

    public String periodoTexto() { return inicio.texto() + "|" + fin.texto(); }
    public void disponibilidadCargando() { disponibilidadAviso.setText("Buscando vehículos disponibles..."); }
    public void disponibilidadInvalida(String message) {
        vehiculo.removeAllItems();
        disponibilidadAviso.setText(message);
    }
    public void onPeriodoChanged(Runnable action) {
        javax.swing.Timer timer = new javax.swing.Timer(450, event -> action.run());
        timer.setRepeats(false);
        Runnable changed = () -> {
            if (!editando || actualizandoPeriodo) return;
            vehiculo.removeAllItems();
            disponibilidadAviso.setText("Actualizando disponibilidad...");
            timer.restart();
        };
        inicio.onChange(changed);
        fin.onChange(changed);
    }
    public boolean isEditando() { return editando; }

    private LocalDateTime parseFechaHora(String value) {
        try { return LocalDateTime.parse(value.trim(), FECHA_HORA); }
        catch (DateTimeParseException exception) {
            throw new IllegalArgumentException("Ingresa fecha y hora con formato AAAA-MM-DD HH:mm.");
        }
    }

    private LocalDate parseFecha(String value) {
        if (value.isBlank()) return null;
        try { return LocalDate.parse(value.trim()); }
        catch (DateTimeParseException exception) {
            throw new IllegalArgumentException("Los filtros de fecha usan el formato AAAA-MM-DD.");
        }
    }

    private BigDecimal parseImporte(String value, String label) {
        try { return new BigDecimal(value.trim()); }
        catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Ingresa un valor válido para " + label + ".");
        }
    }

    private long parseKilometraje(String value) {
        try { return Long.parseLong(value.trim()); }
        catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Ingresa un kilometraje entero válido.");
        }
    }

    public JButton buscarButton() { return buscar; }
    public JButton actualizarButton() { return actualizar; }
    public JButton nuevoButton() { return nuevo; }
    public JButton detalleButton() { return verDetalle; }
    public JButton guardarButton() { return guardar; }
    public JButton editarButton() { return editar; }
    public JButton cancelarButton() { return cancelar; }
    public JButton activarButton() { return activar; }
    public JButton finalizarButton() { return finalizar; }
    public JButton limpiarButton() { return limpiar; }
    public JButton disponiblesButton() { return disponibles; }
    public JTextField filtroField() { return filtro; }

    public record Periodo(LocalDateTime inicio, LocalDateTime fin) { }
    public record Filtros(String texto, LocalDate desde, LocalDate hasta, EstadoAlquiler estado) { }
    public record Devolucion(LocalDateTime fecha, long kilometraje) { }

    private static final class AlquilerTableModel extends AbstractTableModel {
        private final String[] columns = {"Placa", "Cliente", "Inicio", "Fin", "Tarifa diaria", "Estado"};
        private List<Alquiler> alquileres = new ArrayList<>();

        public void setAlquileres(List<Alquiler> alquileres) {
            this.alquileres = new ArrayList<>(alquileres);
            fireTableDataChanged();
        }
        public Alquiler getAlquiler(int row) { return alquileres.get(row); }
        @Override public int getRowCount() { return alquileres.size(); }
        @Override public int getColumnCount() { return columns.length; }
        @Override public String getColumnName(int column) { return columns[column]; }
        @Override public Object getValueAt(int row, int column) {
            Alquiler alquiler = alquileres.get(row);
            return switch (column) {
                case 0 -> alquiler.placa();
                case 1 -> alquiler.nombreCliente();
                case 2 -> FECHA_VISIBLE.format(alquiler.fechaInicio());
                case 3 -> FECHA_VISIBLE.format(alquiler.fechaFin());
                case 4 -> alquiler.tarifaDiaria().toPlainString();
                case 5 -> alquiler.estado().etiqueta();
                default -> "";
            };
        }
    }
}
