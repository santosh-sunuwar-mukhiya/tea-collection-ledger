package view;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableColumnModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.text.NumberFormat;
import java.util.Locale;

/**
 * Shared factories for buttons, labels, fields and tables. Reusing these
 * helpers keeps sizing, colours and interaction states consistent across all
 * screens without repeating styling code in every panel.
 */
public final class UiSupport {
    private static final String ALIGNMENTS_KEY = "ui.columnAlignments";

    private UiSupport() { }

    // ---------------------------------------------------------------------
    // Buttons
    // ---------------------------------------------------------------------

    public static JButton primaryButton(String text) {
        return styledButton(text, UiTheme.PRIMARY, UiTheme.SECONDARY, new Color(0x123A25),
                UiTheme.SURFACE, UiTheme.PRIMARY, true, 8, 8, 14, true);
    }

    public static JButton secondaryButton(String text) {
        return styledButton(text, UiTheme.SURFACE, new Color(0xF1F7EE), new Color(0xE2EEDF),
                UiTheme.PRIMARY, UiTheme.BORDER_STRONG, true, 8, 8, 14, true);
    }

    public static JButton destructiveButton(String text) {
        return styledButton(text, UiTheme.DANGER_BG, UiTheme.DANGER_HOVER, UiTheme.DANGER_PRESSED,
                UiTheme.DANGER_FG, UiTheme.DANGER_BORDER, true, 8, 8, 14, true);
    }

    /** White button for a dark green header or hero area. */
    public static JButton onDarkButton(String text) {
        return styledButton(text, UiTheme.SURFACE, new Color(0xEAF3E8), new Color(0xDCE9DA),
                UiTheme.PRIMARY, UiTheme.SURFACE, true, 8, 8, 14, true);
    }

    /** Secondary green button used beside an on-dark primary action. */
    public static JButton onDarkSecondaryButton(String text) {
        return styledButton(text, UiTheme.SECONDARY, new Color(0x2F7C4E), new Color(0x1F5937),
                UiTheme.SURFACE, new Color(0x4F8B68), true, 8, 8, 14, true);
    }

    public static JButton navButton(String text) {
        JButton button = styledButton(text, UiTheme.SIDEBAR_BG, UiTheme.SIDEBAR_HOVER,
                UiTheme.SIDEBAR_PRESSED, UiTheme.SIDEBAR_TEXT, null, false, 6, 9, 12, false);
        button.setHorizontalAlignment(SwingConstants.LEFT);
        return button;
    }

    public static void setNavActive(JButton button, boolean active) {
        if (button.getUI() instanceof UiButtonUI ui) {
            if (active) {
                ui.setPalette(UiTheme.SIDEBAR_ACTIVE, new Color(0x2E7549), new Color(0x1F5936),
                        UiTheme.SURFACE, null);
            } else {
                ui.setPalette(UiTheme.SIDEBAR_BG, UiTheme.SIDEBAR_HOVER, UiTheme.SIDEBAR_PRESSED,
                        UiTheme.SIDEBAR_TEXT, null);
            }
            button.repaint();
        }
    }

    private static JButton styledButton(String text, Color background, Color hover, Color pressed,
                                        Color foreground, Color border, boolean showBorder, int arc,
                                        int padVertical, int padHorizontal, boolean centered) {
        JButton button = new JButton(text);
        button.setUI(new UiButtonUI(background, hover, pressed, foreground, border, showBorder, arc));
        button.setFont(UiTheme.BODY_BOLD);
        button.setForeground(foreground);
        button.setBackground(background);
        button.setBorder(BorderFactory.createEmptyBorder(padVertical, padHorizontal, padVertical, padHorizontal));
        button.setOpaque(false);
        button.setContentAreaFilled(false);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setRolloverEnabled(true);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setHorizontalAlignment(centered ? SwingConstants.CENTER : SwingConstants.LEFT);
        return button;
    }

    // ---------------------------------------------------------------------
    // Labels, cards and layout helpers
    // ---------------------------------------------------------------------

    public static JLabel heading(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UiTheme.TITLE);
        label.setForeground(UiTheme.PRIMARY);
        return label;
    }

    public static JLabel sectionTitle(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UiTheme.SECTION);
        label.setForeground(UiTheme.PRIMARY);
        return label;
    }

    public static JLabel fieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UiTheme.BODY);
        label.setForeground(UiTheme.TEXT);
        return label;
    }

    public static JLabel mutedLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UiTheme.SMALL);
        label.setForeground(UiTheme.MUTED);
        return label;
    }

    /** White surface with a consistent border, padding and section heading. */
    public static JPanel card(String title) {
        JPanel panel = new JPanel(new BorderLayout(0, UiTheme.SPACE_12));
        panel.setBackground(UiTheme.SURFACE);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER),
                BorderFactory.createEmptyBorder(16, 18, 16, 18)));
        panel.add(sectionTitle(title), BorderLayout.NORTH);
        return panel;
    }

    /** Reusable KPI card used by both dashboards. */
    public static JPanel metricCard(String captionText, JLabel value) {
        JPanel panel = new JPanel(new BorderLayout(0, UiTheme.SPACE_8));
        panel.setBackground(UiTheme.SURFACE);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER),
                BorderFactory.createEmptyBorder(16, 18, 16, 18)));
        JLabel caption = mutedLabel(captionText);
        value.setFont(UiTheme.CARD_VALUE);
        value.setForeground(UiTheme.PRIMARY);
        panel.add(caption, BorderLayout.NORTH);
        panel.add(value, BorderLayout.CENTER);
        return panel;
    }

    public static JPanel toolbarPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new javax.swing.BoxLayout(panel, javax.swing.BoxLayout.Y_AXIS));
        panel.setBackground(UiTheme.SURFACE);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER),
                BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        return panel;
    }

    public static JPanel toolbarRow() {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, UiTheme.SPACE_8, 4));
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        return row;
    }

    // ---------------------------------------------------------------------
    // Inputs
    // ---------------------------------------------------------------------

    public static JTextField textField(int columns) {
        JTextField field = new JTextField(columns);
        styleField(field);
        return field;
    }

    public static JPasswordField passwordField(int columns) {
        JPasswordField field = new JPasswordField(columns);
        styleField(field);
        return field;
    }

    public static void styleField(JTextField field) {
        field.setFont(UiTheme.BODY);
        field.setForeground(UiTheme.TEXT);
        field.setBackground(UiTheme.SURFACE);
        field.setCaretColor(UiTheme.TEXT);
        field.setBorder(fieldBorder(false));
        field.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent event) {
                field.setBorder(fieldBorder(true));
            }

            @Override
            public void focusLost(FocusEvent event) {
                field.setBorder(fieldBorder(false));
            }
        });
    }

    private static Border fieldBorder(boolean focused) {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(focused ? UiTheme.SECONDARY : UiTheme.BORDER_STRONG),
                BorderFactory.createEmptyBorder(5, 8, 5, 8));
    }

    public static <T> JComboBox<T> comboBox(T[] items) {
        JComboBox<T> box = new JComboBox<>(items);
        styleCombo(box);
        return box;
    }

    public static void styleCombo(JComboBox<?> box) {
        box.setFont(UiTheme.BODY);
        box.setForeground(UiTheme.TEXT);
        box.setBackground(UiTheme.SURFACE);
        box.setMaximumRowCount(15);
        box.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER_STRONG),
                BorderFactory.createEmptyBorder(5, 6, 5, 4)));
    }

    // ---------------------------------------------------------------------
    // Tables
    // ---------------------------------------------------------------------

    public static DefaultTableModel model(String[] columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
    }

    public static JTable table(DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setFont(UiTheme.BODY);
        table.setForeground(UiTheme.TEXT);
        table.setBackground(UiTheme.SURFACE);
        table.setRowHeight(UiTheme.TABLE_ROW_HEIGHT);
        table.setFillsViewportHeight(true);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(UiTheme.BORDER);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setSelectionBackground(UiTheme.SELECTION_BG);
        table.setSelectionForeground(UiTheme.SELECTION_FG);

        int[] alignments = new int[model.getColumnCount()];
        for (int i = 0; i < alignments.length; i++) alignments[i] = SwingConstants.LEFT;
        table.putClientProperty(ALIGNMENTS_KEY, alignments);
        for (int i = 0; i < table.getColumnModel().getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(
                    new UiCellRenderer(SwingConstants.LEFT, false));
        }

        JTableHeader header = table.getTableHeader();
        header.setReorderingAllowed(false);
        header.setFont(UiTheme.BODY_BOLD);
        header.setBackground(UiTheme.TABLE_HEADER_BG);
        header.setForeground(UiTheme.TABLE_HEADER_FG);
        header.setPreferredSize(new Dimension(0, UiTheme.TABLE_HEADER_HEIGHT));
        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable source, Object value, boolean selected,
                                                           boolean focused, int row, int column) {
                JLabel label = (JLabel) super.getTableCellRendererComponent(
                        source, value, selected, focused, row, column);
                label.setOpaque(true);
                label.setBackground(UiTheme.TABLE_HEADER_BG);
                label.setForeground(UiTheme.TABLE_HEADER_FG);
                label.setFont(UiTheme.BODY_BOLD);
                label.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
                int[] align = (int[]) source.getClientProperty(ALIGNMENTS_KEY);
                label.setHorizontalAlignment(align != null && column < align.length
                        ? align[column] : SwingConstants.LEFT);
                return label;
            }
        });
        return table;
    }

    public static void alignColumn(JTable table, int column, int alignment) {
        updateAlignment(table, column, alignment);
        table.getColumnModel().getColumn(column).setCellRenderer(new UiCellRenderer(alignment, false));
        table.getTableHeader().repaint();
    }

    public static void statusColumn(JTable table, int column) {
        updateAlignment(table, column, SwingConstants.CENTER);
        table.getColumnModel().getColumn(column).setCellRenderer(
                new UiCellRenderer(SwingConstants.CENTER, true));
        table.getTableHeader().repaint();
    }

    private static void updateAlignment(JTable table, int column, int alignment) {
        int[] align = (int[]) table.getClientProperty(ALIGNMENTS_KEY);
        if (align == null) {
            align = new int[table.getColumnCount()];
            for (int i = 0; i < align.length; i++) align[i] = SwingConstants.LEFT;
            table.putClientProperty(ALIGNMENTS_KEY, align);
        }
        if (column >= 0 && column < align.length) align[column] = alignment;
    }

    public static void setColumnWidths(JTable table, int... widths) {
        TableColumnModel columns = table.getColumnModel();
        for (int i = 0; i < widths.length && i < columns.getColumnCount(); i++) {
            columns.getColumn(i).setPreferredWidth(widths[i]);
        }
    }

    /** Keeps the columns at readable widths and allows horizontal scrolling when needed. */
    public static void fixedColumnWidths(JTable table, int... widths) {
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        TableColumnModel columns = table.getColumnModel();
        for (int i = 0; i < widths.length && i < columns.getColumnCount(); i++) {
            columns.getColumn(i).setPreferredWidth(widths[i]);
            columns.getColumn(i).setWidth(widths[i]);
        }
    }

    public static JScrollPane scroll(JTable table) {
        JScrollPane pane = new JScrollPane(table);
        pane.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
        pane.getViewport().setBackground(UiTheme.SURFACE);
        pane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        pane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        return pane;
    }

    /** Compact scroll pane sized to show a small fixed number of rows. */
    public static JScrollPane compactScroll(JTable table, int visibleRows, int preferredWidth) {
        JScrollPane pane = scroll(table);
        int height = UiTheme.TABLE_HEADER_HEIGHT + visibleRows * table.getRowHeight() + 2;
        pane.setPreferredSize(new Dimension(preferredWidth, height));
        return pane;
    }

    private static final class UiCellRenderer extends DefaultTableCellRenderer {
        private final int alignment;
        private final boolean status;

        private UiCellRenderer(int alignment, boolean status) {
            this.alignment = alignment;
            this.status = status;
            setHorizontalAlignment(alignment);
        }

        @Override
        public Component getTableCellRendererComponent(JTable source, Object value, boolean selected,
                                                       boolean focused, int row, int column) {
            super.getTableCellRendererComponent(source, value, selected, focused, row, column);
            setHorizontalAlignment(alignment);
            setFont(status ? UiTheme.BODY_BOLD : UiTheme.BODY);
            setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
            setOpaque(true);
            String text = value == null ? "" : value.toString();
            if (selected) {
                setBackground(UiTheme.SELECTION_BG);
                setForeground(UiTheme.SELECTION_FG);
            } else if (status && "Paid".equalsIgnoreCase(text)) {
                setBackground(UiTheme.PAID_BG);
                setForeground(UiTheme.PAID_FG);
            } else if (status && "Pending".equalsIgnoreCase(text)) {
                setBackground(UiTheme.PENDING_BG);
                setForeground(UiTheme.PENDING_FG);
            } else {
                setBackground(row % 2 == 0 ? UiTheme.SURFACE : UiTheme.ROW_ALT);
                setForeground(UiTheme.TEXT);
            }
            return this;
        }
    }

    // ---------------------------------------------------------------------
    // Formatting and small helpers
    // ---------------------------------------------------------------------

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
