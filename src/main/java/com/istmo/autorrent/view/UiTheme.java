package com.istmo.autorrent.view;

import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.border.AbstractBorder;
import javax.swing.text.JTextComponent;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableCellRenderer;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

public final class UiTheme {
    public static final Color BACKGROUND = new Color(247, 249, 251);
    public static final Color SURFACE = Color.WHITE;
    public static final Color BORDER = new Color(222, 229, 233);
    public static final Color TEXT = new Color(32, 49, 57);
    public static final Color MUTED = new Color(103, 119, 126);
    public static final Color ACCENT = new Color(23, 111, 103);
    public static final Color ACCENT_HOVER = new Color(18, 91, 84);
    public static final Color ACCENT_LIGHT = new Color(231, 244, 241);
    public static final Color ERROR = new Color(169, 55, 56);
    public static final Color NAVY = new Color(20, 42, 61);
    public static final Color NAVY_SELECTED = new Color(38, 77, 101);
    public static final Color NAVY_MUTED = new Color(159, 180, 195);
    public static final int SPACE = 16;
    public static final int CONTROL_HEIGHT = 38;

    private UiTheme() { }

    public static Font font(int size, boolean bold) {
        return new Font("Segoe UI", bold ? Font.BOLD : Font.PLAIN, size);
    }

    public static Border cardBorder() {
        return BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDER, 1, true),
                BorderFactory.createEmptyBorder(SPACE, SPACE, SPACE, SPACE));
    }

    public static void primary(JButton button) {
        button.setBackground(ACCENT);
        button.setForeground(Color.WHITE);
        button.setFont(font(13, true));
        styleButton(button);
    }

    public static void secondary(JButton button) {
        button.setBackground(SURFACE);
        button.setForeground(TEXT);
        button.setFont(font(13, false));
        styleButton(button);
    }

    private static void styleButton(JButton button) {
        button.setUI(new RoundedButtonUI());
        button.setFocusPainted(false);
        button.setContentAreaFilled(false);
        button.setOpaque(false);
        button.setRolloverEnabled(true);
        button.setBorder(BorderFactory.createEmptyBorder(10, 17, 10, 17));
        button.setPreferredSize(new Dimension(button.getPreferredSize().width, CONTROL_HEIGHT));
    }

    public static void input(JTextComponent field) {
        field.setFont(font(13, false));
        field.setForeground(TEXT);
        field.setBackground(SURFACE);
        field.setBorder(new FocusBorder());
        installFocusRepaint(field);
    }

    public static void combo(JComboBox<?> combo) {
        combo.setFont(font(13, false));
        combo.setForeground(TEXT);
        combo.setBackground(SURFACE);
        combo.setBorder(new FocusBorder());
        combo.setPreferredSize(new Dimension(combo.getPreferredSize().width, CONTROL_HEIGHT));
        installFocusRepaint(combo);
    }

    public static void table(JTable table, int... rightAlignedColumns) {
        table.setFont(font(13, false));
        table.setRowHeight(40);
        table.setFillsViewportHeight(true);
        table.setBackground(SURFACE);
        table.setForeground(TEXT);
        table.setSelectionBackground(ACCENT_LIGHT);
        table.setSelectionForeground(TEXT);
        table.setGridColor(BORDER);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setDefaultRenderer(Object.class, cellRenderer(SwingConstants.LEFT));
        table.getTableHeader().setBackground(SURFACE);
        table.getTableHeader().setForeground(MUTED);
        table.getTableHeader().setFont(font(12, true));
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setDefaultRenderer(headerRenderer(SwingConstants.LEFT));
        for (int column : rightAlignedColumns) {
            table.getColumnModel().getColumn(column).setCellRenderer(cellRenderer(SwingConstants.RIGHT));
            table.getColumnModel().getColumn(column).setHeaderRenderer(headerRenderer(SwingConstants.RIGHT));
        }
    }

    public static JPanel fieldGroup(String text, JComponent input) {
        JPanel group = new JPanel(new BorderLayout(0, 6));
        group.setOpaque(false);
        JLabel caption = new JLabel(text);
        caption.setFont(font(12, true));
        caption.setForeground(MUTED);
        group.add(caption, BorderLayout.NORTH);
        group.add(input, BorderLayout.CENTER);
        return group;
    }

    public static JPanel detailGroup(String text, JComponent value) {
        value.setFont(font(14, true));
        return fieldGroup(text, value);
    }

    public static JScrollPane formScroll(JComponent content) {
        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(SURFACE);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        return scroll;
    }

    public static TableCellRenderer statusRenderer() {
        return new StatusRenderer();
    }

    private static DefaultTableCellRenderer cellRenderer(int alignment) {
        return new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean selected, boolean focus, int row, int column) {
                super.getTableCellRendererComponent(table, value, selected, focus, row, column);
                setHorizontalAlignment(alignment);
                setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
                return this;
            }
        };
    }

    private static DefaultTableCellRenderer headerRenderer(int alignment) {
        return new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean selected, boolean focus, int row, int column) {
                super.getTableCellRendererComponent(table, value, selected, focus, row, column);
                setOpaque(true);
                setBackground(SURFACE);
                setForeground(MUTED);
                setFont(font(12, true));
                setHorizontalAlignment(alignment);
                setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER),
                        BorderFactory.createEmptyBorder(9, 12, 9, 12)));
                return this;
            }
        };
    }

    private static void installFocusRepaint(JComponent component) {
        if (Boolean.TRUE.equals(component.getClientProperty("istmo.focusListener"))) return;
        component.putClientProperty("istmo.focusListener", true);
        component.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override public void focusGained(java.awt.event.FocusEvent event) { component.repaint(); }
            @Override public void focusLost(java.awt.event.FocusEvent event) { component.repaint(); }
        });
    }

    public static void styleModule(JPanel module) {
        if (module instanceof VehiculoView || module instanceof PanelPrincipalView
                || module instanceof AlquilerView || module instanceof ClienteView
                || module instanceof VentaView || module instanceof UsuarioView
                || module instanceof ServicioTallerView || module instanceof RespaldoView
                || module instanceof OrdenTrabajoView || module instanceof ReporteView) return;
        styleChildren(module);
        module.setBackground(BACKGROUND);
    }

    private static void styleChildren(Container parent) {
        for (Component component : parent.getComponents()) {
            if (component instanceof JPanel panel) panel.setBackground(SURFACE);
            if (component instanceof JLabel label) {
                if (label.getFont().getSize() < 17) label.setFont(font(13, label.getFont().isBold()));
                label.setForeground(TEXT);
            }
            if (component instanceof JButton button) {
                String caption = button.getText();
                if (caption.startsWith("Nuevo") || caption.startsWith("Nueva") || caption.startsWith("Guardar")
                        || caption.startsWith("Registrar") || caption.startsWith("Abrir orden")
                        || caption.startsWith("Crear respaldo")) primary(button);
                else secondary(button);
            }
            if (component instanceof JTextComponent field) input(field);
            if (component instanceof JComboBox<?> combo) combo(combo);
            if (component instanceof JTable table) table(table);
            if (component instanceof JPanel || component instanceof JScrollPane
                    || component instanceof JViewport || component instanceof JSplitPane)
                styleChildren((Container) component);
        }
    }

    private static final class FocusBorder extends AbstractBorder {
        @Override public Insets getBorderInsets(Component component) { return new Insets(8, 10, 8, 10); }
        @Override public Insets getBorderInsets(Component component, Insets insets) {
            insets.set(8, 10, 8, 10);
            return insets;
        }
        @Override public void paintBorder(Component component, Graphics graphics, int x, int y, int width, int height) {
            Graphics2D canvas = (Graphics2D) graphics.create();
            canvas.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            canvas.setColor(component.isFocusOwner() ? ACCENT : BORDER);
            canvas.setStroke(new BasicStroke(component.isFocusOwner() ? 2f : 1f));
            canvas.draw(new RoundRectangle2D.Float(x + 1, y + 1, width - 3, height - 3, 9, 9));
            canvas.dispose();
        }
    }

    private static final class RoundedButtonUI extends BasicButtonUI {
        @Override public void paint(Graphics graphics, JComponent component) {
            JButton button = (JButton) component;
            Graphics2D canvas = (Graphics2D) graphics.create();
            canvas.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color fill = button.getBackground();
            if (button.getModel().isRollover()) fill = button.getForeground().equals(Color.WHITE)
                    ? ACCENT_HOVER : BACKGROUND;
            if (!button.isEnabled()) fill = BACKGROUND;
            canvas.setColor(fill);
            canvas.fillRoundRect(1, 1, button.getWidth() - 3, button.getHeight() - 3, 9, 9);
            canvas.setColor(button.isFocusOwner() ? ACCENT : button.getForeground().equals(Color.WHITE) ? fill : BORDER);
            canvas.setStroke(new BasicStroke(button.isFocusOwner() ? 2f : 1f));
            canvas.drawRoundRect(1, 1, button.getWidth() - 3, button.getHeight() - 3, 9, 9);
            canvas.dispose();
            super.paint(graphics, component);
        }
    }

    private static final class StatusRenderer extends JPanel implements TableCellRenderer {
        private final JLabel badge = new JLabel() {
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D canvas = (Graphics2D) graphics.create();
                canvas.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                canvas.setColor(getBackground());
                canvas.fillRoundRect(0, 2, getWidth(), getHeight() - 4, 12, 12);
                canvas.dispose();
                super.paintComponent(graphics);
            }
        };

        private StatusRenderer() {
            super(new FlowLayout(FlowLayout.LEFT, 12, 0));
            badge.setOpaque(false);
            badge.setFont(font(12, true));
            badge.setBorder(BorderFactory.createEmptyBorder(5, 9, 5, 9));
            add(badge);
        }

        @Override public Component getTableCellRendererComponent(JTable table, Object value,
                boolean selected, boolean focus, int row, int column) {
            String status = String.valueOf(value);
            badge.setText(status);
            if (status.equals("Activo") || status.equals("Disponible")) {
                badge.setForeground(ACCENT);
                badge.setBackground(ACCENT_LIGHT);
            } else if (status.equals("Reservado") || status.equals("Abierta")
                    || status.equals("Diagnóstico") || status.equals("En proceso")) {
                badge.setForeground(new Color(111, 85, 40));
                badge.setBackground(new Color(247, 239, 218));
            } else {
                badge.setForeground(MUTED);
                badge.setBackground(BACKGROUND);
            }
            setBackground(selected ? table.getSelectionBackground() : table.getBackground());
            return this;
        }
    }
}
