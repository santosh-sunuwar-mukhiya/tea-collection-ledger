package view;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.Component;
import java.text.NumberFormat;
import java.util.Locale;

public final class UiSupport {
    private UiSupport() { }

    public static JButton button(String text) {
        JButton button = new JButton(text);
        button.setFont(UiTheme.BODY_BOLD);
        button.setBackground(UiTheme.GREEN);
        button.setForeground(UiTheme.WHITE);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
        button.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        return button;
    }

    public static JButton sidebarButton(String text) {
        JButton button = button(text);
        button.setHorizontalAlignment(JButton.LEFT);
        button.setBackground(UiTheme.DARK_GREEN);
        button.setBorder(BorderFactory.createEmptyBorder(12, 18, 12, 12));
        return button;
    }

    public static JLabel heading(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UiTheme.TITLE);
        label.setForeground(UiTheme.DARK_GREEN);
        return label;
    }

    public static DefaultTableModel model(String[] columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
    }

    public static JTable table(DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setFont(UiTheme.BODY);
        table.setRowHeight(27);
        table.setFillsViewportHeight(true);
        table.setShowVerticalLines(false);
        table.setGridColor(UiTheme.LIGHT_GREEN);
        table.getTableHeader().setFont(UiTheme.BODY_BOLD);
        table.getTableHeader().setBackground(UiTheme.DARK_GREEN);
        table.getTableHeader().setForeground(UiTheme.WHITE);
        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable source, Object value, boolean selected,
                                                           boolean focused, int row, int column) {
                Component component = super.getTableCellRendererComponent(source, value, selected, focused, row, column);
                if (!selected) component.setBackground(row % 2 == 0 ? UiTheme.WHITE : UiTheme.LIGHT_GREEN);
                component.setForeground(UiTheme.TEXT);
                setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
                return component;
            }
        };
        renderer.setFont(UiTheme.BODY);
        for (int i = 0; i < table.getColumnModel().getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(renderer);
        }
        return table;
    }

    public static JScrollPane scroll(JTable table) {
        JScrollPane pane = new JScrollPane(table);
        pane.setBorder(BorderFactory.createEmptyBorder());
        pane.getViewport().setBackground(UiTheme.WHITE);
        return pane;
    }

    public static String npr(double amount) {
        NumberFormat format = NumberFormat.getNumberInstance(Locale.US);
        format.setMinimumFractionDigits(2);
        format.setMaximumFractionDigits(2);
        return "NPR " + format.format(amount);
    }

    public static String decimal(double number) {
        return String.format(Locale.US, "%.2f", number);
    }

    public static void pad(Component component, int top, int left, int bottom, int right) {
        if (component instanceof javax.swing.JComponent swing) {
            swing.setBorder(BorderFactory.createEmptyBorder(top, left, bottom, right));
        }
    }
}
