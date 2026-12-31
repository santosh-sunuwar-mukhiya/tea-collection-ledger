package view;

import controller.LedgerController;
import model.CollectionRecord;
import model.Farmer;
import model.TeaGrade;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;

public class FarmerDashboardPanel extends JPanel {
    private final MainFrame frame;
    private final LedgerController controller;
    private final JLabel welcome = new JLabel();
    private final JLabel profileId = new JLabel("-");
    private final JLabel profilePhone = new JLabel("-");
    private final JLabel profileVillage = new JLabel("-");
    private final JLabel profileJoined = new JLabel("-");
    private final JLabel earned = new JLabel();
    private final JLabel paid = new JLabel();
    private final JLabel pending = new JLabel();
    private final DefaultTableModel salesModel = UiSupport.model(
            new String[]{"Date", "Grade", "Kg", "Rate / kg", "Amount", "Payment"});
    private final DefaultTableModel ratesModel = UiSupport.model(
            new String[]{"Tea grade", "NPR / kg"});
    private String currentFarmerId;

    public FarmerDashboardPanel(MainFrame frame, LedgerController controller) {
        this.frame = frame;
        this.controller = controller;
        setLayout(new BorderLayout());
        setBackground(UiTheme.BACKGROUND);

        JPanel header = createHeader();
        JPanel content = new JPanel(new BorderLayout(0, UiTheme.SPACE_16));
        content.setBackground(UiTheme.BACKGROUND);
        content.setBorder(BorderFactory.createEmptyBorder(20, UiTheme.PAGE_MARGIN, 22, UiTheme.PAGE_MARGIN));

        JPanel profileCard = new JPanel(new GridLayout(1, 4, UiTheme.SPACE_16, 0));
        profileCard.setBackground(UiTheme.SURFACE);
        profileCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER),
                BorderFactory.createEmptyBorder(14, 18, 14, 18)));
        profileCard.add(profileDetail("Farmer ID", profileId));
        profileCard.add(profileDetail("Phone", profilePhone));
        profileCard.add(profileDetail("Village", profileVillage));
        profileCard.add(profileDetail("Join date", profileJoined));

        JPanel summary = new JPanel(new BorderLayout(0, UiTheme.SPACE_12));
        summary.setOpaque(false);
        summary.add(profileCard, BorderLayout.NORTH);
        JPanel cards = new JPanel(new GridLayout(1, 3, UiTheme.SPACE_16, 0));
        cards.setOpaque(false);
        cards.add(UiSupport.metricCard("Total earned", earned));
        cards.add(UiSupport.metricCard("Paid", paid));
        cards.add(UiSupport.metricCard("Pending", pending));
        summary.add(cards, BorderLayout.CENTER);

        JTable salesTable = UiSupport.table(salesModel);
        UiSupport.setColumnWidths(salesTable, 85, 75, 60, 95, 105, 80);
        UiSupport.alignColumn(salesTable, 2, SwingConstants.RIGHT);
        UiSupport.alignColumn(salesTable, 3, SwingConstants.RIGHT);
        UiSupport.alignColumn(salesTable, 4, SwingConstants.RIGHT);
        UiSupport.statusColumn(salesTable, 5);
        JPanel sales = UiSupport.card("My daily leaf sales");
        sales.add(UiSupport.scroll(salesTable), BorderLayout.CENTER);

        JTable ratesTable = UiSupport.table(ratesModel);
        UiSupport.setColumnWidths(ratesTable, 130, 100);
        UiSupport.alignColumn(ratesTable, 1, SwingConstants.RIGHT);
        JPanel rates = UiSupport.card("Current rates");
        rates.add(UiSupport.compactScroll(ratesTable, 4, 210), BorderLayout.CENTER);

        // The holder keeps the rates card at its natural height instead of
        // stretching it to the full height of the sales panel.
        JPanel ratesHolder = new JPanel(new BorderLayout());
        ratesHolder.setOpaque(false);
        ratesHolder.setPreferredSize(new Dimension(260, 0));
        ratesHolder.add(rates, BorderLayout.NORTH);

        JPanel lower = new JPanel(new BorderLayout(UiTheme.SPACE_16, 0));
        lower.setOpaque(false);
        lower.add(sales, BorderLayout.CENTER);
        lower.add(ratesHolder, BorderLayout.EAST);

        content.add(summary, BorderLayout.NORTH);
        content.add(lower, BorderLayout.CENTER);
        add(header, BorderLayout.NORTH);
        add(content, BorderLayout.CENTER);
    }

    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setBackground(UiTheme.PRIMARY);
        header.setBorder(BorderFactory.createEmptyBorder(14, UiTheme.PAGE_MARGIN, 14, 20));

        JPanel welcomeStack = new JPanel(new GridLayout(2, 1, 0, 1));
        welcomeStack.setOpaque(false);
        JLabel eyebrow = new JLabel("ILAM TEA LEDGER  /  FARMER PORTAL");
        eyebrow.setFont(UiTheme.SMALL_BOLD);
        eyebrow.setForeground(UiTheme.PALE_TEXT);
        welcome.setFont(UiTheme.SECTION);
        welcome.setForeground(UiTheme.SURFACE);
        welcomeStack.add(eyebrow);
        welcomeStack.add(welcome);

        JButton logout = UiSupport.onDarkButton("Logout");
        logout.addActionListener(event -> frame.logout());
        header.add(welcomeStack, BorderLayout.CENTER);
        header.add(logout, BorderLayout.EAST);
        return header;
    }

    private JPanel profileDetail(String captionText, JLabel value) {
        JPanel panel = new JPanel(new BorderLayout(0, 4));
        panel.setOpaque(false);
        panel.add(UiSupport.mutedLabel(captionText), BorderLayout.NORTH);
        value.setFont(UiTheme.BODY_BOLD);
        value.setForeground(UiTheme.TEXT);
        panel.add(value, BorderLayout.CENTER);
        return panel;
    }

    public void showFarmer(String farmerId) {
        currentFarmerId = farmerId;
        refresh();
    }

    private void refresh() {
        Farmer farmer = controller.getFarmer(currentFarmerId);
        if (farmer == null) {
            welcome.setText("Farmer profile unavailable");
            profileId.setText("-");
            profilePhone.setText("-");
            profileVillage.setText("-");
            profileJoined.setText("-");
            earned.setText("-");
            paid.setText("-");
            pending.setText("-");
            salesModel.setRowCount(0);
            ratesModel.setRowCount(0);
            return;
        }
        welcome.setText("Welcome, " + farmer.getFullName());
        profileId.setText(farmer.getFarmerId());
        profilePhone.setText(farmer.getPhone());
        profileVillage.setText(farmer.getVillageWard());
        profileJoined.setText(farmer.getJoinedDate());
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
}
