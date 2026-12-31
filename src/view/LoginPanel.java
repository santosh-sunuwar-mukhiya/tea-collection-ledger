package view;

import controller.LedgerController;
import model.User;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.Color;
import java.awt.Component;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

public class LoginPanel extends JPanel {
    private final MainFrame frame;
    private final LedgerController controller;
    private final JPanel adminForm = new JPanel(new GridBagLayout());
    private final JPanel farmerForm = new JPanel(new GridBagLayout());
    private final JTextField adminUsername = UiSupport.textField(24);
    private final JPasswordField adminPassword = UiSupport.passwordField(24);
    private final JTextField farmerId = UiSupport.textField(24);
    private final JLabel error = new JLabel(" ");
    private User.Role currentRole = User.Role.ADMIN;

    public LoginPanel(MainFrame frame, LedgerController controller) {
        this.frame = frame;
        this.controller = controller;
        setLayout(new GridBagLayout());
        setBackground(UiTheme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        JPanel card = new JPanel(new GridBagLayout());
        card.setBackground(UiTheme.SURFACE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER),
                BorderFactory.createEmptyBorder(28, 28, 28, 28)));

        buildAdminForm();
        buildFarmerForm();

        // Both forms share the same grid cell. Only one is visible at a time, so
        // GridBagLayout sizes the card to the active form's content height.
        JPanel formStack = new JPanel(new GridBagLayout());
        formStack.setOpaque(false);
        GridBagConstraints stackConstraints = new GridBagConstraints();
        stackConstraints.gridx = 0;
        stackConstraints.gridy = 0;
        stackConstraints.weightx = 1;
        stackConstraints.fill = GridBagConstraints.HORIZONTAL;
        stackConstraints.anchor = GridBagConstraints.NORTHWEST;
        formStack.add(adminForm, stackConstraints);
        formStack.add(farmerForm, stackConstraints);

        error.setFont(UiTheme.SMALL);
        error.setForeground(new Color(0xB3261E));
        JLabel demoNote = new JLabel("<html>Classroom demo authentication only.<br>"
                + "Not production security.</html>");
        demoNote.setFont(UiTheme.SMALL);
        demoNote.setForeground(UiTheme.MUTED);

        JPanel actions = new JPanel(new GridBagLayout());
        actions.setOpaque(false);
        JButton back = UiSupport.secondaryButton("Back to Home");
        back.addActionListener(event -> frame.logout());
        JButton clear = UiSupport.secondaryButton("Clear");
        clear.addActionListener(event -> clearForm());
        JButton signIn = UiSupport.primaryButton("Sign in");
        signIn.addActionListener(event -> login());
        GridBagConstraints actionConstraints = new GridBagConstraints();
        actionConstraints.gridy = 0;
        actionConstraints.fill = GridBagConstraints.HORIZONTAL;
        actionConstraints.gridx = 0;
        actionConstraints.weightx = 1.3;
        actionConstraints.insets = new Insets(0, 0, 0, 8);
        actions.add(back, actionConstraints);
        actionConstraints.gridx = 1;
        actionConstraints.weightx = 0.8;
        actions.add(clear, actionConstraints);
        actionConstraints.gridx = 2;
        actionConstraints.weightx = 1.0;
        actionConstraints.insets = new Insets(0, 0, 0, 0);
        actions.add(signIn, actionConstraints);

        addCardRow(card, formStack, 0, 0);
        addCardRow(card, error, 1, 4);
        addCardRow(card, demoNote, 2, 16);
        addCardRow(card, actions, 3, 0);

        add(card);
        applyMode();
        clearForm();
    }

    private void buildAdminForm() {
        adminForm.setOpaque(false);
        addFormRow(adminForm, UiSupport.heading("Administrator sign-in"), 0, 4);
        addFormRow(adminForm, UiSupport.mutedLabel("Sign in with the classroom administrator account."), 1, 16);
        addFormRow(adminForm, UiSupport.fieldLabel("Username"), 2, 4);
        addFormRow(adminForm, adminUsername, 3, 12);
        addFormRow(adminForm, UiSupport.fieldLabel("Password"), 4, 4);
        addFormRow(adminForm, adminPassword, 5, 0);
    }

    private void buildFarmerForm() {
        farmerForm.setOpaque(false);
        addFormRow(farmerForm, UiSupport.heading("Farmer sign-in"), 0, 4);
        addFormRow(farmerForm, UiSupport.mutedLabel("Enter your registered Farmer ID to view your own records."), 1, 16);
        addFormRow(farmerForm, UiSupport.fieldLabel("Farmer ID"), 2, 4);
        addFormRow(farmerForm, farmerId, 3, 0);
    }

    private void addFormRow(JPanel form, Component component, int row, int bottomGap) {
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.gridy = row;
        constraints.weightx = 1;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.anchor = GridBagConstraints.WEST;
        constraints.insets = new Insets(0, 0, bottomGap, 0);
        form.add(component, constraints);
    }

    private void addCardRow(JPanel card, Component component, int row, int bottomGap) {
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.gridy = row;
        constraints.weightx = 1;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.anchor = GridBagConstraints.WEST;
        constraints.insets = new Insets(0, 0, bottomGap, 0);
        card.add(component, constraints);
    }

    public void prepare(User.Role selectedRole) {
        if (selectedRole != null) currentRole = selectedRole;
        applyMode();
        clearForm();
    }

    private void applyMode() {
        boolean adminMode = currentRole == User.Role.ADMIN;
        adminForm.setVisible(adminMode);
        farmerForm.setVisible(!adminMode);
        error.setText(" ");
        revalidate();
        repaint();
    }

    private void clearForm() {
        adminUsername.setText("");
        adminPassword.setText("");
        farmerId.setText("");
        error.setText(" ");
        if (currentRole == User.Role.ADMIN) adminUsername.requestFocusInWindow();
        else farmerId.requestFocusInWindow();
    }

    private void login() {
        User user;
        if (currentRole == User.Role.ADMIN) {
            String enteredUsername = adminUsername.getText().trim();
            if (enteredUsername.isEmpty()) {
                error.setText("Enter the administrator username.");
                return;
            }
            String enteredPassword = new String(adminPassword.getPassword());
            if (enteredPassword.isEmpty()) {
                error.setText("Enter the administrator password.");
                return;
            }
            user = controller.authenticateAdmin(enteredUsername, enteredPassword);
            if (user == null) {
                error.setText("Incorrect administrator username or password.");
                return;
            }
        } else {
            String enteredId = farmerId.getText().trim();
            if (enteredId.isEmpty()) {
                error.setText("Enter your farmer ID.");
                return;
            }
            user = controller.authenticateFarmer(enteredId);
            if (user == null) {
                error.setText("No farmer was found with that ID.");
                return;
            }
        }

        error.setText(" ");
        frame.loginSucceeded(user);
    }
}
