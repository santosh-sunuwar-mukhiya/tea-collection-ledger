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
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.io.UncheckedIOException;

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

    public AdminDashboardPanel(MainFrame frame, LedgerController controller) {
        this.frame = frame;
        this.controller = controller;
        overview = new OverviewModule();
        farmers = new FarmersModule();
        grades = new GradesModule();
        collections = new CollectionModule();
        payments = new PaymentsModule();
        setLayout(new BorderLayout());
        setBackground(UiTheme.LIGHT_GREEN);

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(UiTheme.DARK_GREEN);
        header.setBorder(BorderFactory.createEmptyBorder(12, 22, 12, 18));
        JLabel brand = new JLabel("ILAM TEA  /  ADMINISTRATION");
        brand.setFont(UiTheme.BODY_BOLD);
        brand.setForeground(UiTheme.WHITE);
        JButton logout = UiSupport.button("Logout");
        logout.setBackground(UiTheme.ACCENT);
        logout.setForeground(UiTheme.DARK_GREEN);
        logout.addActionListener(event -> frame.logout());
        header.add(brand, BorderLayout.CENTER);
        header.add(logout, BorderLayout.EAST);

        JPanel sidebar = new JPanel(new GridLayout(7, 1, 0, 4));
        sidebar.setBackground(UiTheme.DARK_GREEN);
        sidebar.setBorder(BorderFactory.createEmptyBorder(18, 8, 18, 8));
        JLabel menuTitle = new JLabel("  LEDGER MENU");
        menuTitle.setFont(UiTheme.SMALL);
        menuTitle.setForeground(UiTheme.SIDEBAR_TEXT);
        sidebar.add(menuTitle);
        addNavigation(sidebar, "Overview", "overview");
        addNavigation(sidebar, "Farmers", "farmers");
        addNavigation(sidebar, "Tea Grades & Rates", "grades");
        addNavigation(sidebar, "Daily Collection", "collections");
        addNavigation(sidebar, "Payments", "payments");
        sidebar.add(new JLabel());

        moduleCards.add(overview, "overview");
        moduleCards.add(farmers, "farmers");
        moduleCards.add(grades, "grades");
        moduleCards.add(collections, "collections");
        moduleCards.add(payments, "payments");
        add(header, BorderLayout.NORTH);
        add(sidebar, BorderLayout.WEST);
        add(moduleCards, BorderLayout.CENTER);
    }

    public void refreshAll() {
        overview.refresh();
        farmers.reload();
        grades.refresh();
        collections.reload();
        payments.refresh();
        moduleLayout.show(moduleCards, "overview");
    }

    private void addNavigation(JPanel sidebar, String label, String key) {
        JButton button = UiSupport.sidebarButton(label);
        button.addActionListener(event -> {
            if ("overview".equals(key)) overview.refresh();
            if ("farmers".equals(key)) farmers.reload();
            if ("grades".equals(key)) grades.refresh();
            if ("collections".equals(key)) collections.reload();
            if ("payments".equals(key)) payments.refresh();
            moduleLayout.show(moduleCards, key);
        });
        sidebar.add(button);
    }

    private JPanel whitePanel(String title) {
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setBackground(UiTheme.WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(UiTheme.BORDER),
                BorderFactory.createEmptyBorder(14, 14, 14, 14)));
        JLabel heading = new JLabel(title);
        heading.setFont(UiTheme.BODY_BOLD);
        heading.setForeground(UiTheme.DARK_GREEN);
        panel.add(heading, BorderLayout.NORTH);
        return panel;
    }

    private JPanel actionBar() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        panel.setBackground(UiTheme.LIGHT_GREEN);
        return panel;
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
            super(new BorderLayout(0, 14));
            setBackground(UiTheme.LIGHT_GREEN);
            setBorder(BorderFactory.createEmptyBorder(20, 22, 22, 22));
            add(UiSupport.heading("Overview"), BorderLayout.NORTH);
            JPanel center = new JPanel(new BorderLayout(0, 14));
            center.setBackground(UiTheme.LIGHT_GREEN);
            JPanel cards = new JPanel(new GridLayout(1, 4, 12, 0));
            cards.setBackground(UiTheme.LIGHT_GREEN);
            cards.add(metric("Total farmers", farmerCount));
            cards.add(metric("Today's collection", todayKg));
            cards.add(metric("Today's amount", todayAmount));
            cards.add(metric("Pending payments", pendingAmount));
            JPanel latest = whitePanel("Five latest collection records");
            latest.add(UiSupport.scroll(UiSupport.table(latestModel)), BorderLayout.CENTER);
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
        private final JTextField search = new JTextField(13);
        private final JComboBox<String> searchMode = new JComboBox<>(new String[]{"Name (linear)", "ID (binary)"});
        private final JComboBox<String> sortMode = new JComboBox<>(new String[]{"Name", "Total Quantity"});
        private final JLabel algorithmLabel = new JLabel(" ");
        private ArrayList<Farmer> displayedFarmers = new ArrayList<>();

        private FarmersModule() {
            super(new BorderLayout(0, 12));
            setBackground(UiTheme.LIGHT_GREEN);
            setBorder(BorderFactory.createEmptyBorder(20, 22, 22, 22));
            add(UiSupport.heading("Farmers"), BorderLayout.NORTH);
            JPanel body = new JPanel(new BorderLayout(0, 10));
            body.setBackground(UiTheme.LIGHT_GREEN);
            JPanel top = new JPanel(new BorderLayout(0, 7));
            top.setBackground(UiTheme.LIGHT_GREEN);
            JPanel controls = new JPanel(new GridLayout(2, 1, 0, 2));
            controls.setBackground(UiTheme.LIGHT_GREEN);
            JPanel searchControls = actionBar();
            JPanel managementControls = actionBar();
            JButton find = UiSupport.button("Search");
            JButton reset = UiSupport.button("Show all");
            JButton sort = UiSupport.button("Sort");
            JButton add = UiSupport.button("Add Farmer");
            JButton edit = UiSupport.button("Edit");
            JButton delete = UiSupport.button("Delete");
            searchControls.add(searchMode);
            searchControls.add(search);
            searchControls.add(find);
            searchControls.add(reset);
            managementControls.add(sortMode);
            managementControls.add(sort);
            managementControls.add(add);
            managementControls.add(edit);
            managementControls.add(delete);
            controls.add(searchControls);
            controls.add(managementControls);
            algorithmLabel.setFont(UiTheme.SMALL);
            algorithmLabel.setForeground(UiTheme.MUTED);
            top.add(controls, BorderLayout.CENTER);
            top.add(algorithmLabel, BorderLayout.SOUTH);
            body.add(top, BorderLayout.NORTH);
            body.add(UiSupport.scroll(table), BorderLayout.CENTER);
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
            JTextField id = new JTextField(existing == null ? "" : existing.getFarmerId());
            JTextField name = new JTextField(existing == null ? "" : existing.getFullName());
            JTextField phone = new JTextField(existing == null ? "" : existing.getPhone());
            JTextField village = new JTextField(existing == null ? "" : existing.getVillageWard());
            JTextField joined = new JTextField(existing == null ? LocalDate.now().toString() : existing.getJoinedDate());
            JPanel form = new JPanel(new GridLayout(5, 2, 8, 8));
            form.add(new JLabel("Farmer ID")); form.add(id);
            form.add(new JLabel("Full name")); form.add(name);
            form.add(new JLabel("Phone (10 digits)")); form.add(phone);
            form.add(new JLabel("Village / ward")); form.add(village);
            form.add(new JLabel("Joined date (yyyy-MM-dd)")); form.add(joined);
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
        private final DefaultTableModel tableModel = UiSupport.model(new String[]{"Tea grade", "Current rate (NPR / kg)"});
        private final JTable table = UiSupport.table(tableModel);

        private GradesModule() {
            super(new BorderLayout(0, 12));
            setBackground(UiTheme.LIGHT_GREEN);
            setBorder(BorderFactory.createEmptyBorder(20, 22, 22, 22));
            add(UiSupport.heading("Tea Grades & Rates"), BorderLayout.NORTH);
            JPanel body = new JPanel(new BorderLayout(0, 12));
            body.setBackground(UiTheme.LIGHT_GREEN);
            JPanel rates = whitePanel("Active purchase rates");
            rates.add(UiSupport.scroll(table), BorderLayout.CENTER);
            JPanel actions = actionBar();
            JButton edit = UiSupport.button("Edit selected rate");
            JLabel note = new JLabel("New collection records use the current rate; existing records keep their recorded rate.");
            note.setFont(UiTheme.SMALL);
            note.setForeground(UiTheme.MUTED);
            actions.add(edit);
            actions.add(note);
            body.add(actions, BorderLayout.NORTH);
            body.add(rates, BorderLayout.CENTER);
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
        private final JTextField weight = new JTextField(7);
        private final JTextField date = new JTextField(LocalDate.now().toString(), 10);
        private final JLabel calculatedAmount = new JLabel("Amount: NPR 0.00");
        private final JTextField dateFilter = new JTextField(10);
        private final JComboBox<String> sortField = new JComboBox<>(new String[]{"Date", "Weight", "Amount"});
        private final JLabel algorithmLabel = new JLabel(" ");
        private final DefaultTableModel tableModel = UiSupport.model(
                new String[]{"Record", "Farmer", "Date", "Grade", "Kg", "Rate / kg", "Amount", "Status"});
        private final JTable table = UiSupport.table(tableModel);
        private ArrayList<CollectionRecord> displayedRecords = new ArrayList<>();

        private CollectionModule() {
            super(new BorderLayout(0, 12));
            setBackground(UiTheme.LIGHT_GREEN);
            setBorder(BorderFactory.createEmptyBorder(20, 22, 22, 22));
            add(UiSupport.heading("Daily Collection"), BorderLayout.NORTH);
            JPanel body = new JPanel(new BorderLayout(0, 10));
            body.setBackground(UiTheme.LIGHT_GREEN);
            JPanel top = new JPanel(new BorderLayout(0, 8));
            top.setBackground(UiTheme.LIGHT_GREEN);
            JPanel form = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
            form.setBackground(UiTheme.WHITE);
            form.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
            form.add(new JLabel("Farmer"));
            form.add(farmerChoice);
            form.add(new JLabel("Grade"));
            form.add(gradeChoice);
            form.add(new JLabel("Weight kg"));
            form.add(weight);
            form.add(new JLabel("Date"));
            form.add(date);
            form.add(calculatedAmount);
            JButton add = UiSupport.button("Add collection");
            form.add(add);
            JPanel actions = actionBar();
            JButton filter = UiSupport.button("Filter date");
            JButton showAll = UiSupport.button("Show all");
            JButton sort = UiSupport.button("Sort");
            JButton delete = UiSupport.button("Delete selected");
            actions.add(new JLabel("Date (yyyy-MM-dd)"));
            actions.add(dateFilter);
            actions.add(filter);
            actions.add(showAll);
            actions.add(new JLabel("Sort by"));
            actions.add(sortField);
            actions.add(sort);
            actions.add(delete);
            JPanel status = new JPanel(new BorderLayout());
            status.setBackground(UiTheme.LIGHT_GREEN);
            algorithmLabel.setFont(UiTheme.SMALL);
            algorithmLabel.setForeground(UiTheme.MUTED);
            status.add(actions, BorderLayout.CENTER);
            status.add(algorithmLabel, BorderLayout.SOUTH);
            top.add(form, BorderLayout.NORTH);
            top.add(status, BorderLayout.SOUTH);
            JPanel tablePanel = whitePanel("Collection entries");
            tablePanel.add(UiSupport.scroll(table), BorderLayout.CENTER);
            body.add(top, BorderLayout.NORTH);
            body.add(tablePanel, BorderLayout.CENTER);
            add(body, BorderLayout.CENTER);

            farmerChoice.setRenderer((list, value, index, selected, focused) -> {
                JLabel label = new JLabel(value == null ? "" : value.getFarmerId() + " - " + value.getFullName());
                label.setOpaque(true);
                label.setBackground(selected ? UiTheme.LIGHT_GREEN : UiTheme.WHITE);
                label.setFont(UiTheme.BODY);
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
        private final JComboBox<String> method = new JComboBox<>(new String[]{"Cash", "Bank Transfer", "eSewa"});

        private PaymentsModule() {
            super(new BorderLayout(0, 12));
            setBackground(UiTheme.LIGHT_GREEN);
            setBorder(BorderFactory.createEmptyBorder(20, 22, 22, 22));
            add(UiSupport.heading("Payments"), BorderLayout.NORTH);
            JPanel body = new JPanel(new GridLayout(2, 1, 0, 12));
            body.setBackground(UiTheme.LIGHT_GREEN);
            JPanel pending = whitePanel("Farmers with unpaid collection balances");
            pending.add(UiSupport.scroll(pendingTable), BorderLayout.CENTER);
            JPanel controls = actionBar();
            JButton pay = UiSupport.button("Pay selected farmer");
            controls.add(new JLabel("Method"));
            controls.add(method);
            controls.add(pay);
            pending.add(controls, BorderLayout.SOUTH);
            JPanel history = whitePanel("Payment history");
            history.add(UiSupport.scroll(UiSupport.table(historyModel)), BorderLayout.CENTER);
            body.add(pending);
            body.add(history);
            add(body, BorderLayout.CENTER);
            pay.addActionListener(event -> paySelected());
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

    private JPanel metric(String title, JLabel value) {
        JPanel panel = new JPanel(new GridLayout(2, 1, 0, 8));
        panel.setBackground(UiTheme.WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(UiTheme.BORDER),
                BorderFactory.createEmptyBorder(14, 14, 14, 14)));
        JLabel caption = new JLabel(title);
        caption.setFont(UiTheme.BODY);
        caption.setForeground(UiTheme.MUTED);
        value.setFont(UiTheme.BODY_BOLD);
        value.setForeground(UiTheme.DARK_GREEN);
        panel.add(caption);
        panel.add(value);
        return panel;
    }

    private String farmerLabel(String farmerId) {
        Farmer farmer = controller.getFarmer(farmerId);
        return farmer == null ? farmerId : farmer.getFarmerId() + " - " + farmer.getFullName();
    }

    private String algorithmText(String name, double elapsed) {
        return String.format(java.util.Locale.US, "Algorithm: %s | %.2f ms", name, elapsed);
    }
}
