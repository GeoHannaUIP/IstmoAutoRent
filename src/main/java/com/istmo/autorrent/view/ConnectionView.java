package com.istmo.autorrent.view;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.FlowLayout;

public final class ConnectionView extends JPanel {
    private final JButton testConnectionButton = new JButton("Probar conexión");
    private final JTextArea statusArea = new JTextArea("Listo para probar la conexión a MySQL.", 4, 36);

    public ConnectionView() {
        setLayout(new BorderLayout());
        setBackground(UiTheme.BACKGROUND);

        statusArea.setEditable(false);
        statusArea.setLineWrap(true);
        statusArea.setWrapStyleWord(true);

        JPanel content = new JPanel(new BorderLayout(12, 12));
        content.setBorder(javax.swing.BorderFactory.createEmptyBorder(16, 16, 16, 16));
        content.add(new JLabel("Conexión a la base de datos"), BorderLayout.NORTH);
        content.add(statusArea, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.add(testConnectionButton);
        content.add(actions, BorderLayout.SOUTH);
        add(content, BorderLayout.CENTER);
    }

    public JButton getTestConnectionButton() {
        return testConnectionButton;
    }

    public void setStatus(String status) {
        statusArea.setText(status);
    }

    public void setTesting(boolean testing) {
        testConnectionButton.setEnabled(!testing);
    }
}
