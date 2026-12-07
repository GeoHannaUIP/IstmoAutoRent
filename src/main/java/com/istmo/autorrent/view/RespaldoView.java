package com.istmo.autorrent.view;

import com.istmo.autorrent.config.DatabaseConnection;
import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.nio.file.Files;

public final class RespaldoView extends JPanel {
    private final JTextField dumpExecutable = new JTextField(config("MYSQLDUMP_EXE", "mysqldump"));
    private final JTextField mysqlExecutable = new JTextField(config("MYSQL_EXE", "mysql"));
    private final JTextField backupPath = new JTextField();
    private final JTextField restorePath = new JTextField();
    private final JButton chooseBackup = new JButton("Elegir carpeta");
    private final JButton chooseRestore = new JButton("Seleccionar respaldo");
    private final JButton create = new JButton("Crear respaldo");
    private final JButton restore = new JButton("Restaurar en prueba");
    private final JLabel status = new JLabel("Listo.");
    private static final DateTimeFormatter BACKUP_NAME = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    public RespaldoView() {
        setLayout(new BorderLayout());
        setBackground(UiTheme.BACKGROUND);
        for (JTextField field : new JTextField[]{dumpExecutable, mysqlExecutable, backupPath, restorePath})
            UiTheme.input(field);
        backupPath.setEditable(false);
        for (JButton button : new JButton[]{chooseBackup, chooseRestore, restore}) UiTheme.secondary(button);
        UiTheme.primary(create);
        restore.setForeground(UiTheme.ERROR);
        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(UiTheme.BACKGROUND);
        content.setBorder(BorderFactory.createEmptyBorder(18, 22, 22, 22));
        content.add(section("Crear respaldo", "Elige una carpeta; se creará un archivo .sql nuevo.",
                "Ejecutable mysqldump", dumpExecutable, "Archivo de salida", backupPath, chooseBackup, create));
        content.add(Box.createVerticalStrut(18));
        content.add(section("Restaurar copia en prueba", "Solo se permite una instancia de prueba separada y vacía.",
                "Ejecutable mysql", mysqlExecutable, "Archivo para restaurar", restorePath, chooseRestore, restore));
        content.add(Box.createVerticalStrut(18));
        JPanel message = new JPanel(new BorderLayout());
        message.setBackground(UiTheme.ACCENT_LIGHT);
        message.setBorder(UiTheme.cardBorder());
        status.setFont(UiTheme.font(13, false));
        status.setForeground(UiTheme.TEXT);
        message.add(status, BorderLayout.CENTER);
        message.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(message);
        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(UiTheme.BACKGROUND);
        add(scroll, BorderLayout.CENTER);
        chooseBackup.addActionListener(event -> elegirDestinoRespaldo());
        chooseRestore.addActionListener(event -> elegirRestauracion());
    }

    private JPanel section(String title, String hint, String executableLabel, JTextField executable,
                           String fileLabel, JTextField path, JButton chooser, JButton action) {
        JPanel card = new JPanel(new BorderLayout(0, 16));
        card.setBackground(UiTheme.SURFACE);
        card.setBorder(UiTheme.cardBorder());
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        JPanel heading = new JPanel(new GridLayout(0, 1, 0, 4));
        heading.setOpaque(false);
        JLabel name = new JLabel(title);
        name.setFont(UiTheme.font(18, true));
        name.setForeground(UiTheme.TEXT);
        JLabel description = new JLabel(hint);
        description.setFont(UiTheme.font(12, false));
        description.setForeground(UiTheme.MUTED);
        heading.add(name);
        heading.add(description);
        card.add(heading, BorderLayout.NORTH);
        JPanel fields = new JPanel(new GridLayout(0, 1, 0, 14));
        fields.setOpaque(false);
        fields.add(UiTheme.fieldGroup(executableLabel, executable));
        JPanel pathRow = new JPanel(new BorderLayout(10, 0));
        pathRow.setOpaque(false);
        pathRow.add(path, BorderLayout.CENTER);
        pathRow.add(chooser, BorderLayout.EAST);
        fields.add(UiTheme.fieldGroup(fileLabel, pathRow));
        card.add(fields, BorderLayout.CENTER);
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        footer.setOpaque(false);
        footer.add(action);
        card.add(footer, BorderLayout.SOUTH);
        return card;
    }

    public boolean elegirDestinoRespaldo() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Seleccionar carpeta para el respaldo");
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        chooser.setApproveButtonText("Usar esta carpeta");
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return false;
        Path folder = chooser.getSelectedFile().toPath();
        String baseName = "istmo_autorrent_" + LocalDateTime.now().format(BACKUP_NAME);
        Path output = folder.resolve(baseName + ".sql");
        for (int suffix = 2; Files.exists(output); suffix++)
            output = folder.resolve(baseName + "_" + suffix + ".sql");
        backupPath.setText(output.toString());
        return true;
    }

    private void elegirRestauracion() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Seleccionar respaldo existente");
        chooser.setFileFilter(new FileNameExtensionFilter("Respaldo SQL (*.sql)", "sql"));
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION)
            restorePath.setText(chooser.getSelectedFile().toPath().toString());
    }

    public Path backupPath() { return backupPath.getText().isBlank() ? null : Path.of(backupPath.getText().trim()); }
    public Path restorePath() { return restorePath.getText().isBlank() ? null : Path.of(restorePath.getText().trim()); }
    public String dumpExecutable() { return dumpExecutable.getText().trim(); }
    public String mysqlExecutable() { return mysqlExecutable.getText().trim(); }
    public JButton createButton() { return create; }
    public JButton restoreButton() { return restore; }
    public void status(String text) { status.setText(text); }
    public void busy(boolean value) {
        create.setEnabled(!value); restore.setEnabled(!value);
        chooseBackup.setEnabled(!value); chooseRestore.setEnabled(!value);
        dumpExecutable.setEnabled(!value); mysqlExecutable.setEnabled(!value);
    }

    private static String config(String name, String fallback) {
        String value = DatabaseConnection.getConfiguredValue(name);
        return value == null || value.isBlank() ? fallback : value;
    }
}
