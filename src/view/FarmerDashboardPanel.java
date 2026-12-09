package view;

import controller.LedgerController;
import model.CollectionRecord;
import model.Farmer;
import model.TeaGrade;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.GridLayout;

public class FarmerDashboardPanel extends JPanel {
    private final MainFrame frame;
    private final LedgerController controller;
    private final JLabel welcome = new JLabel();
    private final JLabel profile = new JLabel();
    private final JLabel earned = new JLabel();
    private final JLabel paid = new JLabel();
    private final JLabel pending = new JLabel();
    private final DefaultTableModel salesModel = UiSupport.model(
            new String[]{"Date", "Grade", "Kg", "Rate / kg", "Amount", "Payment"});
    private final DefaultTableModel ratesModel = UiSupport.model(new String[]{"Today's grade rates", "NPR / kg"});
    private String currentFarmerId;

    public FarmerDashboardPanel(MainFrame frame, LedgerController controller) {
        this.frame = frame;
        this.controller = controller;
        setLayout(new BorderLayout(0, 0));
        setBackground(UiTheme.LIGHT_GREEN);
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(UiTheme.DARK_GREEN);
        header.setBorder(BorderFactory.createEmptyBorder(16, 26, 16, 22));
        welcome.setFont(UiTheme.TITLE);
        welcome.setForeground(UiTheme.WHITE);
        JButton logout = UiSupport.button("Logout");
        logout.setBackground(UiTheme.ACCENT);
        logout.setForeground(UiTheme.DARK_GREEN);
        logout.addActionListener(event -> frame.logout());
        header.add(welcome, BorderLayout.CENTER);
        header.add(logout, BorderLayout.EAST);

        JPanel content = new JPanel(new BorderLayout(14, 14));
        content.setBackground(UiTheme.LIGHT_GREEN);
        content.setBorder(BorderFactory.createEmptyBorder(20, 24, 22, 24));
        JPanel summary = new JPanel(new BorderLayout(0, 12));
        summary.setBackground(UiTheme.LIGHT_GREEN);
        profile.setFont(UiTheme.BODY);
        profile.setForeground(UiTheme.TEXT);
        JPanel cards = new JPanel(new GridLayout(1, 3, 12, 0));
        cards.setBackground(UiTheme.LIGHT_GREEN);
        cards.add(metric("Total earned", earned));
        cards.add(metric("Paid", paid));
        cards.add(metric("Pending", pending));
        summary.add(profile, BorderLayout.NORTH);
        summary.add(cards, BorderLayout.CENTER);

        JPanel lower = new JPanel(new BorderLayout(14, 0));
        lower.setBackground(UiTheme.LIGHT_GREEN);
        JPanel sales = whitePanel("My daily leaf sales", UiSupport.scroll(UiSupport.table(salesModel)));
        JPanel rates = whitePanel("Current rates", UiSupport.scroll(UiSupport.table(ratesModel)));
        lower.add(sales, BorderLayout.CENTER);
        lower.add(rates, BorderLayout.EAST);
        rates.setPreferredSize(new java.awt.Dimension(280, 300));
        content.add(summary, BorderLayout.NORTH);
        content.add(lower, BorderLayout.CENTER);
        add(header, BorderLayout.NORTH);
        add(content, BorderLayout.CENTER);
    }

    public void showFarmer(String farmerId) {
        currentFarmerId = farmerId;
        refresh();
    }

    private void refresh() {
        Farmer farmer = controller.getFarmer(currentFarmerId);
        if (farmer == null) {
            welcome.setText("Farmer profile unavailable");
            profile.setText("");
            return;
        }
        welcome.setText("Welcome, " + farmer.getFullName());
        profile.setText("Farmer ID: " + farmer.getFarmerId() + "     Phone: " + farmer.getPhone()
                + "     Village: " + farmer.getVillageWard() + "     Joined: " + farmer.getJoinedDate());
        double[] totals = controller.getFarmerTotals(currentFarmerId);
        earned.setText(UiSupport.npr(totals[0]));
        paid.setText(UiSupport.npr(totals[1]));
        pending.setText(UiSupport.npr(totals[2]));
        salesModel.setRowCount(0);
        for (CollectionRecord record : controller.getRecordsForFarmer(currentFarmerId)) {
            salesModel.addRow(new Object[]{record.getDate(), record.getGradeName(), UiSupport.decimal(record.getWeightKg()),
                    UiSupport.npr(record.getRateAtTime()), UiSupport.npr(record.getAmount()),
                    record.isPaid() ? "Paid" : "Pending"});
        }
        ratesModel.setRowCount(0);
        for (TeaGrade grade : controller.getGrades()) {
            ratesModel.addRow(new Object[]{grade.getGradeName(), UiSupport.npr(grade.getRatePerKg())});
        }
    }

    private JPanel metric(String title, JLabel value) {
        JPanel panel = new JPanel(new GridLayout(2, 1, 0, 8));
        panel.setBackground(UiTheme.WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(UiTheme.BORDER),
                BorderFactory.createEmptyBorder(14, 16, 14, 16)));
        JLabel caption = new JLabel(title);
        caption.setFont(UiTheme.BODY);
        caption.setForeground(UiTheme.MUTED);
        value.setFont(UiTheme.BODY_BOLD);
        value.setForeground(UiTheme.DARK_GREEN);
        panel.add(caption);
        panel.add(value);
        return panel;
    }

    private JPanel whitePanel(String title, JScrollPane table) {
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setBackground(UiTheme.WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(UiTheme.BORDER),
                BorderFactory.createEmptyBorder(14, 14, 14, 14)));
        JLabel label = new JLabel(title);
        label.setFont(UiTheme.BODY_BOLD);
        label.setForeground(UiTheme.DARK_GREEN);
        panel.add(label, BorderLayout.NORTH);
        panel.add(table, BorderLayout.CENTER);
        return panel;
    }
}
