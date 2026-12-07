package com.istmo.autorrent.view;

import javax.swing.*;
import java.awt.*;
import java.text.ParseException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;

public final class FechaHoraSelector extends JPanel {
    private final JSpinner dia = new JSpinner(new SpinnerDateModel());
    private final JSpinner hora = new JSpinner(new SpinnerDateModel());

    public FechaHoraSelector() {
        super(new GridLayout(1, 2, 10, 0));
        setOpaque(false);
        dia.setEditor(new JSpinner.DateEditor(dia, "dd/MM/yyyy"));
        hora.setEditor(new JSpinner.DateEditor(hora, "HH:mm"));
        preparar(dia);
        preparar(hora);
        add(UiTheme.fieldGroup("Día", dia));
        add(UiTheme.fieldGroup("Hora", hora));
    }

    private void preparar(JSpinner spinner) {
        JFormattedTextField editor = ((JSpinner.DefaultEditor) spinner.getEditor()).getTextField();
        UiTheme.input(editor);
        spinner.setFont(UiTheme.font(13, false));
        spinner.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER, 1, true));
        spinner.setPreferredSize(new Dimension(145, UiTheme.CONTROL_HEIGHT));
    }

    public LocalDateTime valor() {
        try {
            dia.commitEdit();
            hora.commitEdit();
        } catch (ParseException exception) {
            throw new IllegalArgumentException("Selecciona un día y una hora válidos.");
        }
        ZoneId zone = ZoneId.systemDefault();
        LocalDateTime fecha = ((Date) dia.getValue()).toInstant().atZone(zone).toLocalDate().atStartOfDay();
        LocalDateTime tiempo = ((Date) hora.getValue()).toInstant().atZone(zone).toLocalDateTime();
        return fecha.withHour(tiempo.getHour()).withMinute(tiempo.getMinute());
    }

    public void valor(LocalDateTime value) {
        Date date = Date.from(value.atZone(ZoneId.systemDefault()).toInstant());
        dia.setValue(date);
        hora.setValue(date);
    }

    public void onChange(Runnable action) {
        dia.addChangeListener(event -> action.run());
        hora.addChangeListener(event -> action.run());
    }

    public String texto() {
        return ((JSpinner.DefaultEditor) dia.getEditor()).getTextField().getText() + " "
                + ((JSpinner.DefaultEditor) hora.getEditor()).getTextField().getText();
    }

    public void editable(boolean enabled) {
        dia.setEnabled(enabled);
        hora.setEnabled(enabled);
    }
}
