package view;

import controller.LedgerController;
import controller.TimedResult;
import model.CollectionRecord;
import model.Farmer;
import model.Payment;
import model.TeaGrade;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class AdminDashboardPanel extends JPanel {
    private final MainFrame frame;
    private final LedgerController controller;
    private final CardLayout moduleLayout = new CardLayout();
    private final JPanel moduleCards = new JPanel(moduleLayout);
    private final OverviewModule overview;
    private final FarmersModule farmers;
    private final GradesModule grades;
    private final CollectionModule collections;
    private final PaymentsModule payments;
    private final Map<String, JButton> navButtons = new HashMap<>();

    public AdminDashboardPanel(MainFrame frame, LedgerController controller) {
        this.frame = frame;
        this.controller = controller;
        overview = new OverviewModule();
        farmers = new FarmersModule();
        grades = new GradesModule();
        collections = new CollectionModule();
        payments = new PaymentsModule();
        setLayout(new BorderLayout());
        setBackground(UiTheme.BACKGROUND);

        JPanel header = createHeader();
        JPanel sidebar = createSidebar();

        moduleCards.add(overview, "overview");
        moduleCards.add(farmers, "farmers");
        moduleCards.add(grades, "grades");
        moduleCards.add(collections, "collections");
        moduleCards.add(payments, "payments");
        add(header, BorderLayout.NORTH);
        add(sidebar, BorderLayout.WEST);
        add(moduleCards, BorderLayout.CENTER);
        showModule("overview");
    }

    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setBackground(UiTheme.PRIMARY);
        header.setBorder(BorderFactory.createEmptyBorder(12, UiTheme.PAGE_MARGIN, 12, 20));

        JPanel identity = new JPanel(new GridLayout(2, 1, 0, 1));
        identity.setOpaque(false);
        JLabel brand = new JLabel("Ilam Tea Leaf Collection Ledger");
        brand.setFont(UiTheme.BRAND);
        brand.setForeground(UiTheme.SURFACE);
        JLabel section = new JLabel("Administration");
        section.setFont(UiTheme.SMALL);
        section.setForeground(UiTheme.PALE_TEXT);
        identity.add(brand);
        identity.add(section);

        JButton logout = UiSupport.onDarkButton("Logout");
        logout.addActionListener(event -> frame.logout());
        header.add(identity, BorderLayout.CENTER);
        header.add(logout, BorderLayout.EAST);
        return header;
    }

    private JPanel createSidebar() {
        JPanel sidebar = new JPanel();
        sidebar.setLayout(new javax.swing.BoxLayout(sidebar, javax.swing.BoxLayout.Y_AXIS));
        sidebar.setBackground(UiTheme.SIDEBAR_BG);
        sidebar.setBorder(BorderFactory.createEmptyBorder(16, 10, 16, 10));
        sidebar.setPreferredSize(new Dimension(UiTheme.SIDEBAR_WIDTH, 0));

        JLabel menuTitle = new JLabel("LEDGER MENU");
        menuTitle.setFont(UiTheme.SMALL_BOLD);
        menuTitle.setForeground(UiTheme.SIDEBAR_MUTED);
        menuTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        menuTitle.setBorder(BorderFactory.createEmptyBorder(0, 8, 8, 0));
        sidebar.add(menuTitle);

        addNavigation(sidebar, "Overview", "overview");
        addNavigation(sidebar, "Farmers", "farmers");
        addNavigation(sidebar, "Tea Grades & Rates", "grades");
        addNavigation(sidebar, "Daily Collection", "collections");
        addNavigation(sidebar, "Payments", "payments");
        sidebar.add(javax.swing.Box.createVerticalGlue());
        return sidebar;
    }

    public void refreshAll() {
        overview.refresh();
        farmers.reload();
        grades.refresh();
        collections.reload();
        payments.refresh();
        showModule("overview");
    }

    private void addNavigation(JPanel sidebar, String label, String key) {
        JButton button = UiSupport.navButton(label);
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        button.setPreferredSize(new Dimension(UiTheme.SIDEBAR_WIDTH - 20, 36));
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        button.addActionListener(event -> {
            if ("overview".equals(key)) overview.refresh();
            if ("farmers".equals(key)) farmers.reload();
            if ("grades".equals(key)) grades.refresh();
            if ("collections".equals(key)) collections.reload();
            if ("payments".equals(key)) payments.refresh();
            showModule(key);
        });
        navButtons.put(key, button);
        sidebar.add(button);
        sidebar.add(javax.swing.Box.createVerticalStrut(4));
    }

    private void showModule(String key) {
        moduleLayout.show(moduleCards, key);
        for (Map.Entry<String, JButton> entry : navButtons.entrySet()) {
            UiSupport.setNavActive(entry.getValue(), entry.getKey().equals(key));
        }
    }

    private JPanel whitePanel(String title) {
        return UiSupport.card(title);
    }

    private void showError(Component parent, Exception exception) {
        JOptionPane.showMessageDialog(parent, exception.getMessage(), "Unable to complete", JOptionPane.ERROR_MESSAGE);
    }

    private class OverviewModule extends JPanel {
        private final JLabel farmerCount = new JLabel();
        private final JLabel todayKg = new JLabel();
        private final JLabel todayAmount = new JLabel();
        private final JLabel pendingAmount = new JLabel();
        private final DefaultTableModel latestModel = UiSupport.model(
                new String[]{"Record", "Farmer", "Date", "Grade", "Kg", "Amount", "Status"});

        private OverviewModule() {
            super(new BorderLayout(0, UiTheme.SPACE_16));
            setBackground(UiTheme.BACKGROUND);
            setBorder(BorderFactory.createEmptyBorder(UiTheme.PAGE_MARGIN, UiTheme.PAGE_MARGIN,
                    UiTheme.PAGE_MARGIN, UiTheme.PAGE_MARGIN));
            add(UiSupport.heading("Overview"), BorderLayout.NORTH);

            JPanel center = new JPanel(new BorderLayout(0, UiTheme.SPACE_16));
            center.setOpaque(false);

            // A 2x2 KPI grid keeps the large values readable at 900px width.
            JPanel cards = new JPanel(new GridLayout(2, 2, UiTheme.SPACE_16, UiTheme.SPACE_16));
            cards.setOpaque(false);
            cards.add(UiSupport.metricCard("Total farmers", farmerCount));
            cards.add(UiSupport.metricCard("Today's collection", todayKg));
            cards.add(UiSupport.metricCard("Today's amount", todayAmount));
            cards.add(UiSupport.metricCard("Pending payments", pendingAmount));

            JPanel latest = whitePanel("Five latest collection records");
            JTable latestTable = UiSupport.table(latestModel);
            UiSupport.setColumnWidths(latestTable, 65, 145, 90, 65, 55, 95, 70);
            UiSupport.alignColumn(latestTable, 4, SwingConstants.RIGHT);
            UiSupport.alignColumn(latestTable, 5, SwingConstants.RIGHT);
            UiSupport.statusColumn(latestTable, 6);
            latest.add(UiSupport.scroll(latestTable), BorderLayout.CENTER);

            center.add(cards, BorderLayout.NORTH);
            center.add(latest, BorderLayout.CENTER);
            add(center, BorderLayout.CENTER);
        }

        private void refresh() {
            farmerCount.setText(String.valueOf(controller.getFarmers().size()));
            double[] today = controller.getTodayTotals();
            todayKg.setText(UiSupport.decimal(today[0]) + " kg");
            todayAmount.setText(UiSupport.npr(today[1]));
            pendingAmount.setText(UiSupport.npr(controller.getPendingTotal()));
            latestModel.setRowCount(0);
            for (CollectionRecord record : controller.getLatestRecords(5)) {
                latestModel.addRow(new Object[]{record.getRecordId(), farmerLabel(record.getFarmerId()), record.getDate(),
                        record.getGradeName(), UiSupport.decimal(record.getWeightKg()), UiSupport.npr(record.getAmount()),
                        record.isPaid() ? "Paid" : "Pending"});
            }
        }
    }

    private class FarmersModule extends JPanel {
        private final DefaultTableModel tableModel = UiSupport.model(
                new String[]{"Farmer ID", "Full name", "Phone", "Village / ward", "Joined"});
        private final JTable table = UiSupport.table(tableModel);
        private final JTextField search = UiSupport.textField(13);
        private final JComboBox<String> searchMode = UiSupport.comboBox(
                new String[]{"Name (linear)", "ID (binary)"});
        private final JComboBox<String> sortMode = UiSupport.comboBox(
                new String[]{"Name", "Total Quantity"});
        private final JLabel algorithmLabel = UiSupport.mutedLabel(" ");
        private ArrayList<Farmer> displayedFarmers = new ArrayList<>();

        private FarmersModule() {
            super(new BorderLayout(0, UiTheme.SPACE_12));
            setBackground(UiTheme.BACKGROUND);
            setBorder(BorderFactory.createEmptyBorder(UiTheme.PAGE_MARGIN, UiTheme.PAGE_MARGIN,
                    UiTheme.PAGE_MARGIN, UiTheme.PAGE_MARGIN));
            add(UiSupport.heading("Farmers"), BorderLayout.NORTH);

            UiSupport.setColumnWidths(table, 75, 160, 110, 150, 95);

            JPanel body = new JPanel(new BorderLayout(0, UiTheme.SPACE_12));
            body.setOpaque(false);

            JPanel toolbar = UiSupport.toolbarPanel();
            JPanel searchRow = UiSupport.toolbarRow();
            searchRow.add(UiSupport.fieldLabel("Search"));
            searchRow.add(searchMode);
            searchRow.add(search);
            JButton find = UiSupport.secondaryButton("Search");
            JButton reset = UiSupport.secondaryButton("Show All");
            searchRow.add(find);
            searchRow.add(reset);

            JPanel secondRow = new JPanel(new BorderLayout(12, 0));
            secondRow.setOpaque(false);
            secondRow.setAlignmentX(Component.LEFT_ALIGNMENT);
            JPanel sortRow = UiSupport.toolbarRow();
            sortRow.add(UiSupport.fieldLabel("Sort by"));
            sortRow.add(sortMode);
            JButton sort = UiSupport.secondaryButton("Sort");
            sortRow.add(sort);
            JPanel management = UiSupport.toolbarRow();
            JButton add = UiSupport.primaryButton("Add Farmer");
            JButton edit = UiSupport.secondaryButton("Edit");
            JButton delete = UiSupport.destructiveButton("Delete");
            management.add(add);
            management.add(edit);
            management.add(delete);
            secondRow.add(sortRow, BorderLayout.WEST);
            secondRow.add(management, BorderLayout.EAST);
            toolbar.add(searchRow);
            toolbar.add(secondRow);

            JPanel top = new JPanel(new BorderLayout(0, 4));
            top.setOpaque(false);
            top.add(toolbar, BorderLayout.NORTH);
            top.add(algorithmLabel, BorderLayout.SOUTH);

            JPanel tableCard = whitePanel("Farmer register");
            tableCard.add(UiSupport.scroll(table), BorderLayout.CENTER);

            body.add(top, BorderLayout.NORTH);
            body.add(tableCard, BorderLayout.CENTER);
            add(body, BorderLayout.CENTER);

            find.addActionListener(event -> findFarmers());
            reset.addActionListener(event -> reload());
            sort.addActionListener(event -> sortFarmers());
            add.addActionListener(event -> showFarmerDialog(null));
            edit.addActionListener(event -> editSelected());
            delete.addActionListener(event -> deleteSelected());
        }

        private void reload() {
            displayedFarmers = controller.getFarmers();
            algorithmLabel.setText(" ");
            displayFarmers(displayedFarmers);
        }

        private void findFarmers() {
            String query = search.getText().trim();
            if (query.isEmpty()) {
                showError(this, new IllegalArgumentException("Enter a farmer name or ID to search."));
                return;
            }
            if (searchMode.getSelectedIndex() == 0) {
                TimedResult<ArrayList<Farmer>> result = controller.searchFarmersByName(query);
                displayedFarmers = result.getValue();
                algorithmLabel.setText(algorithmText("Linear Search", result.getElapsedMilliseconds()));
            } else {
                TimedResult<Farmer> result = controller.searchFarmerById(query);
                displayedFarmers = new ArrayList<>();
                if (result.getValue() != null) displayedFarmers.add(result.getValue());
                algorithmLabel.setText(algorithmText("Binary Search", result.getElapsedMilliseconds()));
            }
            displayFarmers(displayedFarmers);
        }

        private void sortFarmers() {
            if (sortMode.getSelectedIndex() == 0) {
                TimedResult<ArrayList<Farmer>> result = controller.sortFarmersByName(true);
                displayedFarmers = result.getValue();
                algorithmLabel.setText(algorithmText("Bubble Sort (Name)", result.getElapsedMilliseconds()));
            } else {
                TimedResult<ArrayList<Farmer>> result = controller.sortFarmersByQuantity(true);
                displayedFarmers = result.getValue();
                algorithmLabel.setText(algorithmText("Bubble Sort (Total Quantity)", result.getElapsedMilliseconds()));
            }
            displayFarmers(displayedFarmers);
        }

        private void displayFarmers(ArrayList<Farmer> rows) {
            tableModel.setRowCount(0);
            for (Farmer farmer : rows) {
                tableModel.addRow(new Object[]{farmer.getFarmerId(), farmer.getFullName(), farmer.getPhone(),
                        farmer.getVillageWard(), farmer.getJoinedDate()});
            }
        }

        private void showFarmerDialog(Farmer existing) {
            JTextField id = UiSupport.textField(18);
            JTextField name = UiSupport.textField(18);
            JTextField phone = UiSupport.textField(18);
            JTextField village = UiSupport.textField(18);
            JTextField joined = UiSupport.textField(18);
            id.setText(existing == null ? "" : existing.getFarmerId());
            name.setText(existing == null ? "" : existing.getFullName());
            phone.setText(existing == null ? "" : existing.getPhone());
            village.setText(existing == null ? "" : existing.getVillageWard());
            joined.setText(existing == null ? LocalDate.now().toString() : existing.getJoinedDate());
            JPanel form = new JPanel(new GridLayout(5, 2, 10, 8));
            form.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
            form.add(UiSupport.fieldLabel("Farmer ID")); form.add(id);
            form.add(UiSupport.fieldLabel("Full name")); form.add(name);
            form.add(UiSupport.fieldLabel("Phone (10 digits)")); form.add(phone);
            form.add(UiSupport.fieldLabel("Village / ward")); form.add(village);
            form.add(UiSupport.fieldLabel("Joined date (yyyy-MM-dd)")); form.add(joined);
            int choice = JOptionPane.showConfirmDialog(this, form,
                    existing == null ? "Add farmer" : "Edit farmer", JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.PLAIN_MESSAGE);
            if (choice != JOptionPane.OK_OPTION) return;
            try {
                if (existing == null) controller.addFarmer(id.getText(), name.getText(), phone.getText(),
                        village.getText(), joined.getText());
                else controller.updateFarmer(existing.getFarmerId(), id.getText(), name.getText(), phone.getText(),
                        village.getText(), joined.getText());
                reload();
            } catch (IllegalArgumentException exception) {
                showError(this, exception);
            } catch (UncheckedIOException exception) {
                showError(this, exception);
            }
        }

        private void editSelected() {
            Farmer selected = selectedFarmer();
            if (selected == null) return;
            showFarmerDialog(selected);
        }

        private void deleteSelected() {
            Farmer selected = selectedFarmer();
            if (selected == null) return;
            int choice = JOptionPane.showConfirmDialog(this,
                    "Delete " + selected.getFullName()
                            + "? Farmers with collection or payment history cannot be deleted.",
                    "Confirm farmer deletion", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (choice == JOptionPane.YES_OPTION) {
                try {
                    controller.deleteFarmer(selected.getFarmerId());
                    reload();
                } catch (IllegalArgumentException exception) {
                    showError(this, exception);
                }
            }
        }

        private Farmer selectedFarmer() {
            int row = table.getSelectedRow();
            if (row < 0 || row >= displayedFarmers.size()) {
                showError(this, new IllegalArgumentException("Select a farmer first."));
                return null;
            }
            return displayedFarmers.get(row);
        }
    }

    private class GradesModule extends JPanel {
        private final DefaultTableModel tableModel = UiSupport.model(
                new String[]{"Tea grade", "Current rate (NPR / kg)"});
        private final JTable table = UiSupport.table(tableModel);

        private GradesModule() {
            super(new BorderLayout(0, UiTheme.SPACE_12));
            setBackground(UiTheme.BACKGROUND);
            setBorder(BorderFactory.createEmptyBorder(UiTheme.PAGE_MARGIN, UiTheme.PAGE_MARGIN,
                    UiTheme.PAGE_MARGIN, UiTheme.PAGE_MARGIN));
            add(UiSupport.heading("Tea Grades & Rates"), BorderLayout.NORTH);

            UiSupport.setColumnWidths(table, 230, 180);
            UiSupport.alignColumn(table, 1, SwingConstants.RIGHT);

            JPanel ratesCard = new JPanel(new BorderLayout(0, UiTheme.SPACE_12));
            ratesCard.setBackground(UiTheme.SURFACE);
            ratesCard.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(UiTheme.BORDER),
                    BorderFactory.createEmptyBorder(16, 18, 16, 18)));

            JButton edit = UiSupport.primaryButton("Edit Selected Rate");
            JPanel header = new JPanel(new BorderLayout(12, 0));
            header.setOpaque(false);
            header.add(UiSupport.sectionTitle("Active purchase rates"), BorderLayout.CENTER);
            header.add(edit, BorderLayout.EAST);

            JPanel headerArea = new JPanel(new BorderLayout(0, 6));
            headerArea.setOpaque(false);
            headerArea.add(header, BorderLayout.NORTH);
            headerArea.add(UiSupport.mutedLabel(
                    "New collection records use the current rate; existing records keep their recorded rate."),
                    BorderLayout.SOUTH);

            ratesCard.add(headerArea, BorderLayout.NORTH);
            ratesCard.add(UiSupport.compactScroll(table, 4, 600), BorderLayout.CENTER);

            JPanel body = new JPanel(new BorderLayout());
            body.setOpaque(false);
            body.add(ratesCard, BorderLayout.NORTH);
            add(body, BorderLayout.CENTER);
            edit.addActionListener(event -> editRate());
        }

        private void refresh() {
            tableModel.setRowCount(0);
            for (TeaGrade grade : controller.getGrades()) {
                tableModel.addRow(new Object[]{grade.getGradeName(), UiSupport.npr(grade.getRatePerKg())});
            }
        }

        private void editRate() {
            int row = table.getSelectedRow();
            if (row < 0) {
                showError(this, new IllegalArgumentException("Select a tea grade first."));
                return;
            }
            TeaGrade grade = controller.getGrades()[row];
            String value = JOptionPane.showInputDialog(this, "Rate per kg for " + grade.getGradeName(),
                    UiSupport.decimal(grade.getRatePerKg()));
            if (value == null) return;
            try {
                controller.updateGradeRate(grade.getGradeName(), Double.parseDouble(value.trim()));
                refresh();
            } catch (NumberFormatException exception) {
                showError(this, new IllegalArgumentException("Enter a valid positive rate."));
            } catch (IllegalArgumentException exception) {
                showError(this, exception);
            } catch (UncheckedIOException exception) {
                showError(this, exception);
            }
        }
    }

    private class CollectionModule extends JPanel {
        private final JComboBox<Farmer> farmerChoice = new JComboBox<>();
        private final JComboBox<String> gradeChoice = new JComboBox<>();
        private final JTextField weight = UiSupport.textField(7);
        private final JTextField date = UiSupport.textField(10);
        private final JLabel calculatedAmount = new JLabel("Amount: NPR 0.00");
        private final JTextField dateFilter = UiSupport.textField(10);
        private final JComboBox<String> sortField = UiSupport.comboBox(
                new String[]{"Date", "Weight", "Amount"});
        private final JLabel algorithmLabel = UiSupport.mutedLabel(" ");
        private final DefaultTableModel tableModel = UiSupport.model(
                new String[]{"Record", "Farmer", "Date", "Grade", "Kg", "Rate / kg", "Amount", "Status"});
        private final JTable table = UiSupport.table(tableModel);
        private ArrayList<CollectionRecord> displayedRecords = new ArrayList<>();

        private CollectionModule() {
            super(new BorderLayout(0, UiTheme.SPACE_12));
            setBackground(UiTheme.BACKGROUND);
            setBorder(BorderFactory.createEmptyBorder(UiTheme.PAGE_MARGIN, UiTheme.PAGE_MARGIN,
                    UiTheme.PAGE_MARGIN, UiTheme.PAGE_MARGIN));
            add(UiSupport.heading("Daily Collection"), BorderLayout.NORTH);

            date.setText(LocalDate.now().toString());
            UiSupport.styleCombo(farmerChoice);
            UiSupport.styleCombo(gradeChoice);
            calculatedAmount.setFont(UiTheme.BODY_BOLD);
            calculatedAmount.setForeground(UiTheme.PRIMARY);

            UiSupport.fixedColumnWidths(table, 70, 150, 90, 65, 60, 85, 100, 75);
            UiSupport.alignColumn(table, 4, SwingConstants.RIGHT);
            UiSupport.alignColumn(table, 5, SwingConstants.RIGHT);
            UiSupport.alignColumn(table, 6, SwingConstants.RIGHT);
            UiSupport.statusColumn(table, 7);

            JPanel formCard = new JPanel(new BorderLayout(0, UiTheme.SPACE_12));
            formCard.setBackground(UiTheme.SURFACE);
            formCard.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(UiTheme.BORDER),
                    BorderFactory.createEmptyBorder(14, 16, 14, 16)));

            JPanel fields = new JPanel(new GridBagLayout());
            fields.setOpaque(false);
            addFormField(fields, "Farmer", farmerChoice, 0, 1.2, 10);
            addFormField(fields, "Grade", gradeChoice, 1, 0.9, 10);
            addFormField(fields, "Weight (kg)", weight, 2, 0.6, 10);
            addFormField(fields, "Date", date, 3, 0.8, 0);

            JPanel formActions = new JPanel(new BorderLayout(12, 0));
            formActions.setOpaque(false);
            formActions.add(calculatedAmount, BorderLayout.WEST);
            JButton add = UiSupport.primaryButton("Add Collection");
            formActions.add(add, BorderLayout.EAST);
            formCard.add(fields, BorderLayout.CENTER);
            formCard.add(formActions, BorderLayout.SOUTH);

            JPanel filterCard = UiSupport.toolbarPanel();
            JPanel filterRow = UiSupport.toolbarRow();
            filterRow.add(UiSupport.fieldLabel("Date (yyyy-MM-dd)"));
            filterRow.add(dateFilter);
            JButton filter = UiSupport.secondaryButton("Filter Date");
            JButton showAll = UiSupport.secondaryButton("Show All");
            filterRow.add(filter);
            filterRow.add(showAll);

            JPanel sortRow = UiSupport.toolbarRow();
            sortRow.add(UiSupport.fieldLabel("Sort by"));
            sortRow.add(sortField);
            JButton sort = UiSupport.secondaryButton("Sort");
            JButton delete = UiSupport.destructiveButton("Delete Selected");
            sortRow.add(sort);
            sortRow.add(delete);
            filterCard.add(filterRow);
            filterCard.add(sortRow);

            JPanel filterArea = new JPanel(new BorderLayout(0, 6));
            filterArea.setOpaque(false);
            filterArea.add(filterCard, BorderLayout.NORTH);
            filterArea.add(algorithmLabel, BorderLayout.SOUTH);

            JPanel topArea = new JPanel(new BorderLayout(0, UiTheme.SPACE_12));
            topArea.setOpaque(false);
            topArea.add(formCard, BorderLayout.NORTH);
            topArea.add(filterArea, BorderLayout.CENTER);

            JPanel tablePanel = whitePanel("Collection entries");
            tablePanel.add(UiSupport.scroll(table), BorderLayout.CENTER);

            JPanel body = new JPanel(new BorderLayout(0, UiTheme.SPACE_12));
            body.setOpaque(false);
            body.add(topArea, BorderLayout.NORTH);
            body.add(tablePanel, BorderLayout.CENTER);
            add(body, BorderLayout.CENTER);

            farmerChoice.setRenderer((list, value, index, selected, focused) -> {
                JLabel label = new JLabel(value == null ? "" : value.getFarmerId() + " - " + value.getFullName());
                label.setOpaque(true);
                label.setBackground(selected ? new Color(0xE3EFDF) : UiTheme.SURFACE);
                label.setForeground(UiTheme.TEXT);
                label.setFont(UiTheme.BODY);
                label.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
                return label;
            });
            farmerChoice.addActionListener(event -> updateAmount());
            gradeChoice.addActionListener(event -> updateAmount());
            weight.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
                @Override
                public void insertUpdate(javax.swing.event.DocumentEvent event) { updateAmount(); }
                @Override
                public void removeUpdate(javax.swing.event.DocumentEvent event) { updateAmount(); }
                @Override
                public void changedUpdate(javax.swing.event.DocumentEvent event) { updateAmount(); }
            });
            add.addActionListener(event -> addCollection());
            filter.addActionListener(event -> filterByDate());
            showAll.addActionListener(event -> reload());
            sort.addActionListener(event -> sortCollections());
            delete.addActionListener(event -> deleteCollection());
        }

        private void addFormField(JPanel panel, String labelText, Component field,
                                  int column, double weightx, int rightGap) {
            GridBagConstraints labelConstraints = new GridBagConstraints();
            labelConstraints.gridx = column;
            labelConstraints.gridy = 0;
            labelConstraints.weightx = weightx;
            labelConstraints.fill = GridBagConstraints.HORIZONTAL;
            labelConstraints.anchor = GridBagConstraints.WEST;
            labelConstraints.insets = new Insets(0, 0, 4, rightGap);
            panel.add(UiSupport.fieldLabel(labelText), labelConstraints);

            GridBagConstraints fieldConstraints = new GridBagConstraints();
            fieldConstraints.gridx = column;
            fieldConstraints.gridy = 1;
            fieldConstraints.weightx = weightx;
            fieldConstraints.fill = GridBagConstraints.HORIZONTAL;
            fieldConstraints.anchor = GridBagConstraints.WEST;
            fieldConstraints.insets = new Insets(0, 0, 0, rightGap);
            panel.add(field, fieldConstraints);
        }

        private void reload() {
            farmerChoice.removeAllItems();
            for (Farmer farmer : controller.getFarmers()) farmerChoice.addItem(farmer);
            gradeChoice.removeAllItems();
            for (TeaGrade grade : controller.getGrades()) gradeChoice.addItem(grade.getGradeName());
            displayedRecords = new ArrayList<>(controller.getCollectionRecords());
            algorithmLabel.setText(" ");
            displayRecords();
            updateAmount();
        }

        private void updateAmount() {
            String selectedGrade = (String) gradeChoice.getSelectedItem();
            try {
                double kg = Double.parseDouble(weight.getText().trim());
                if (selectedGrade != null && kg > 0) calculatedAmount.setText("Amount: " + UiSupport.npr(controller.calculateAmount(selectedGrade, kg)));
                else calculatedAmount.setText("Amount: NPR 0.00");
            } catch (NumberFormatException exception) {
                calculatedAmount.setText("Amount: NPR 0.00");
            }
        }

        private void addCollection() {
            Farmer selectedFarmer = (Farmer) farmerChoice.getSelectedItem();
            String selectedGrade = (String) gradeChoice.getSelectedItem();
            if (selectedFarmer == null || selectedGrade == null) {
                showError(this, new IllegalArgumentException("Add a farmer and grade before entering a collection."));
                return;
            }
            try {
                double kg = Double.parseDouble(weight.getText().trim());
                controller.addCollection(selectedFarmer.getFarmerId(), selectedGrade, kg, date.getText().trim());
                weight.setText("");
                reload();
            } catch (NumberFormatException exception) {
                showError(this, new IllegalArgumentException("Weight must be a positive number."));
            } catch (IllegalArgumentException exception) {
                showError(this, exception);
            } catch (UncheckedIOException exception) {
                showError(this, exception);
            }
        }

        private void filterByDate() {
            String query = dateFilter.getText().trim();
            if (query.isEmpty()) {
                showError(this, new IllegalArgumentException("Enter a date to filter."));
                return;
            }
            try {
                TimedResult<ArrayList<CollectionRecord>> result = controller.searchCollectionsByDate(query);
                displayedRecords = result.getValue();
                algorithmLabel.setText(algorithmText("Linear Search", result.getElapsedMilliseconds()));
                displayRecords();
            } catch (IllegalArgumentException exception) {
                showError(this, exception);
            }
        }

        private void sortCollections() {
            String field = ((String) sortField.getSelectedItem()).toLowerCase();
            TimedResult<ArrayList<CollectionRecord>> result = controller.sortCollections(field, true);
            displayedRecords = result.getValue();
            algorithmLabel.setText(algorithmText("Merge Sort (" + sortField.getSelectedItem() + ")",
                    result.getElapsedMilliseconds()));
            displayRecords();
        }

        private void displayRecords() {
            tableModel.setRowCount(0);
            for (CollectionRecord record : displayedRecords) {
                tableModel.addRow(new Object[]{record.getRecordId(), farmerLabel(record.getFarmerId()), record.getDate(),
                        record.getGradeName(), UiSupport.decimal(record.getWeightKg()),
                        UiSupport.npr(record.getRateAtTime()), UiSupport.npr(record.getAmount()),
                        record.isPaid() ? "Paid" : "Pending"});
            }
        }

        private void deleteCollection() {
            int row = table.getSelectedRow();
            if (row < 0 || row >= displayedRecords.size()) {
                showError(this, new IllegalArgumentException("Select a collection record first."));
                return;
            }
            CollectionRecord record = displayedRecords.get(row);
            int choice = JOptionPane.showConfirmDialog(this, "Delete collection " + record.getRecordId() + "?",
                    "Confirm deletion", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (choice == JOptionPane.YES_OPTION) {
                try {
                    controller.deleteCollection(record.getRecordId());
                    reload();
                } catch (IllegalArgumentException exception) {
                    showError(this, exception);
                } catch (UncheckedIOException exception) {
                    showError(this, exception);
                }
            }
        }
    }

    private class PaymentsModule extends JPanel {
        private final DefaultTableModel pendingModel = UiSupport.model(
                new String[]{"Farmer ID", "Farmer", "Unpaid balance (NPR)"});
        private final DefaultTableModel historyModel = UiSupport.model(
                new String[]{"Payment ID", "Farmer ID", "Amount (NPR)", "Date", "Method"});
        private final JTable pendingTable = UiSupport.table(pendingModel);
        private final JTable historyTable = UiSupport.table(historyModel);
        private final JComboBox<String> method = UiSupport.comboBox(
                new String[]{"Cash", "Bank Transfer", "eSewa"});
        private final JLabel selectionLabel = UiSupport.mutedLabel("No farmer selected");

        private PaymentsModule() {
            super(new BorderLayout(0, UiTheme.SPACE_12));
            setBackground(UiTheme.BACKGROUND);
            setBorder(BorderFactory.createEmptyBorder(UiTheme.PAGE_MARGIN, UiTheme.PAGE_MARGIN,
                    UiTheme.PAGE_MARGIN, UiTheme.PAGE_MARGIN));
            add(UiSupport.heading("Payments"), BorderLayout.NORTH);

            UiSupport.setColumnWidths(pendingTable, 85, 230, 160);
            UiSupport.alignColumn(pendingTable, 2, SwingConstants.RIGHT);
            UiSupport.setColumnWidths(historyTable, 90, 90, 140, 110, 130);
            UiSupport.alignColumn(historyTable, 2, SwingConstants.RIGHT);

            JPanel body = new JPanel(new GridLayout(2, 1, 0, UiTheme.SPACE_16));
            body.setOpaque(false);

            JPanel pending = whitePanel("Unpaid farmer balances");
            pending.add(UiSupport.scroll(pendingTable), BorderLayout.CENTER);

            // A single compact footer keeps the unpaid table usable at 900x600.
            JPanel footer = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 0));
            footer.setOpaque(false);
            footer.add(selectionLabel);
            footer.add(UiSupport.fieldLabel("Payment method"));
            footer.add(method);
            JButton pay = UiSupport.primaryButton("Pay Selected Farmer");
            footer.add(pay);
            pending.add(footer, BorderLayout.SOUTH);

            JPanel history = whitePanel("Payment history");
            history.add(UiSupport.scroll(historyTable), BorderLayout.CENTER);

            body.add(pending);
            body.add(history);
            add(body, BorderLayout.CENTER);

            pay.addActionListener(event -> paySelected());
            pendingTable.getSelectionModel().addListSelectionListener(event -> {
                if (!event.getValueIsAdjusting()) updateSelectionLabel();
            });
        }

        private void refresh() {
            pendingModel.setRowCount(0);
            HashMap<String, Double> balances = controller.getPendingBalances();
            for (Farmer farmer : controller.getFarmers()) {
                Double amount = balances.get(farmer.getFarmerId());
                if (amount != null && amount > 0) {
                    pendingModel.addRow(new Object[]{farmer.getFarmerId(), farmer.getFullName(), UiSupport.npr(amount)});
                }
            }
            historyModel.setRowCount(0);
            for (Payment payment : controller.getPayments()) {
                historyModel.addRow(new Object[]{payment.getPaymentId(), payment.getFarmerId(),
                        UiSupport.npr(payment.getTotalAmount()), payment.getDate(), payment.getMethod()});
            }
            pendingTable.clearSelection();
            selectionLabel.setText("No farmer selected");
        }

        private void updateSelectionLabel() {
            int row = pendingTable.getSelectedRow();
            if (row < 0 || row >= pendingModel.getRowCount()) {
                selectionLabel.setText("No farmer selected");
                return;
            }
            selectionLabel.setText("Selected: " + pendingModel.getValueAt(row, 0) + " - "
                    + pendingModel.getValueAt(row, 1));
        }

        private void paySelected() {
            int row = pendingTable.getSelectedRow();
            if (row < 0) {
                showError(this, new IllegalArgumentException("Select a farmer with an unpaid balance."));
                return;
            }
            String farmerId = String.valueOf(pendingModel.getValueAt(row, 0));
            String amount = String.valueOf(pendingModel.getValueAt(row, 2));
            int choice = JOptionPane.showConfirmDialog(this, "Record payment of " + amount + " for "
                            + farmerLabel(farmerId) + " using " + method.getSelectedItem() + "?",
                    "Confirm payment", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
            if (choice != JOptionPane.YES_OPTION) return;
            try {
                controller.payFarmer(farmerId, (String) method.getSelectedItem());
                refresh();
            } catch (IllegalArgumentException exception) {
                showError(this, exception);
            } catch (UncheckedIOException exception) {
                showError(this, exception);
            }
        }
    }

    private String farmerLabel(String farmerId) {
        Farmer farmer = controller.getFarmer(farmerId);
        return farmer == null ? farmerId : farmer.getFarmerId() + " - " + farmer.getFullName();
    }

    private String algorithmText(String name, double elapsed) {
        return String.format(java.util.Locale.US, "Algorithm: %s | %.2f ms", name, elapsed);
    }
}
