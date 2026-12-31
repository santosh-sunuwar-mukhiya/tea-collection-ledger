package view;

import controller.LedgerController;
import model.User;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.plaf.basic.BasicButtonUI;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;

public class LoginPanel extends JPanel {
    private static final int CARD_CONTENT_WIDTH = 360;
    private static final Color NEUTRAL_BUTTON_BACKGROUND = new Color(0xEDF2EC);

    private final MainFrame frame;
    private final LedgerController controller;
    private final JComboBox<User.Role> role = new JComboBox<>(User.Role.values());
    private final JTextField username = new JTextField();
    private final JPasswordField password = new JPasswordField();
    private final JLabel usernameLabel = label("Username");
    private final JLabel passwordLabel = label("Password");
    private final JLabel error = new JLabel(" ");

    public LoginPanel(MainFrame frame, LedgerController controller) {
        this.frame = frame;
        this.controller = controller;
        setLayout(new GridBagLayout());
        setBackground(UiTheme.LIGHT_GREEN);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        JPanel card = new JPanel(new BorderLayout(0, 14));
        card.setBackground(UiTheme.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER),
                BorderFactory.createEmptyBorder(32, 28, 32, 28)));

        JPanel fields = new JPanel(new GridBagLayout());
        fields.setBackground(UiTheme.WHITE);

        JLabel title = UiSupport.heading("Sign in");
        fields.add(title, rowConstraint(0, 14));
        fields.add(label("Role"), rowConstraint(1, 4));
        fields.add(role, rowConstraint(2, 12));
        fields.add(usernameLabel, rowConstraint(3, 4));
        fields.add(username, rowConstraint(4, 10));
        fields.add(passwordLabel, rowConstraint(5, 4));
        fields.add(password, rowConstraint(6, 10));

        JLabel demoNote = new JLabel("<html>Classroom demo authentication only.<br>"
                + "Not production security.</html>");
        demoNote.setFont(UiTheme.SMALL);
        demoNote.setForeground(UiTheme.MUTED);
        fields.add(demoNote, rowConstraint(7, 12));

        error.setFont(UiTheme.SMALL);
        error.setForeground(new Color(0xB71C1C));
        fields.add(error, rowConstraint(8, 0));

        role.setFont(UiTheme.BODY);
        username.setFont(UiTheme.BODY);
        password.setFont(UiTheme.BODY);
        username.setColumns(20);
        password.setColumns(20);

        // Give the card a stable, compact width while letting its height follow
        // the currently visible fields.
        Dimension rolePreferred = role.getPreferredSize();
        role.setPreferredSize(new Dimension(CARD_CONTENT_WIDTH, rolePreferred.height));

        JPanel actions = new JPanel(new GridLayout(1, 3, 8, 0));
        actions.setBackground(UiTheme.WHITE);
        JButton back = loginButton("Back", UiTheme.WHITE, UiTheme.TEXT, UiTheme.BORDER);
        back.addActionListener(event -> frame.showHome());
        JButton clear = loginButton("Clear", NEUTRAL_BUTTON_BACKGROUND, UiTheme.TEXT,
                UiTheme.BORDER);
        clear.addActionListener(event -> clearForm());
        JButton signIn = loginButton("Sign in", UiTheme.DARK_GREEN, UiTheme.WHITE,
                UiTheme.DARK_GREEN);
        signIn.addActionListener(event -> login());
        actions.add(back);
        actions.add(clear);
        actions.add(signIn);

        card.add(fields, BorderLayout.CENTER);
        card.add(actions, BorderLayout.SOUTH);
        add(card);

        role.addActionListener(event -> {
            applyRoleMode();
            clearForm();
        });
        applyRoleMode();
    }

    public void prepare(User.Role selectedRole) {
        if (selectedRole != null) role.setSelectedItem(selectedRole);
        applyRoleMode();
        clearForm();
    }

    /**
     * macOS Aqua paints native buttons and ignores custom background colours on
     * non-opaque buttons. BasicButtonUI with opaque backgrounds renders the
     * explicit button colours consistently on macOS as well.
     */
    private JButton loginButton(String text, Color background, Color foreground, Color borderColor) {
        JButton button = new JButton(text);
        button.setUI(new BasicButtonUI());
        button.setFont(UiTheme.BODY_BOLD);
        button.setForeground(foreground);
        button.setBackground(background);
        button.setOpaque(true);
        button.setContentAreaFilled(true);
        button.setBorderPainted(true);
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(borderColor),
                BorderFactory.createEmptyBorder(11, 12, 11, 12)));
        return button;
    }

    private GridBagConstraints rowConstraint(int row, int bottomGap) {
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.gridy = row;
        constraints.weightx = 1;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.anchor = GridBagConstraints.WEST;
        constraints.insets = new Insets(0, 0, bottomGap, 0);
        return constraints;
    }

    private void applyRoleMode() {
        boolean adminMode = role.getSelectedItem() == User.Role.ADMIN;
        usernameLabel.setText(adminMode ? "Username" : "Farmer ID");
        passwordLabel.setVisible(adminMode);
        password.setVisible(adminMode);
        revalidate();
        repaint();
    }

    private void clearForm() {
        username.setText("");
        password.setText("");
        error.setText(" ");
        username.requestFocusInWindow();
    }

    private JLabel label(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UiTheme.BODY_BOLD);
        label.setForeground(UiTheme.TEXT);
        return label;
    }

    private void login() {
        User.Role selectedRole = (User.Role) role.getSelectedItem();
        if (selectedRole == null) {
            error.setText("Select a role.");
            return;
        }

        String enteredUsername = username.getText().trim();
        if (enteredUsername.isEmpty()) {
            error.setText(selectedRole == User.Role.ADMIN
                    ? "Enter the administrator username."
                    : "Enter your farmer ID.");
            return;
        }

        User user;
        if (selectedRole == User.Role.ADMIN) {
            String enteredPassword = new String(password.getPassword());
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
            user = controller.authenticateFarmer(enteredUsername);
            if (user == null) {
                error.setText("No farmer was found with that ID.");
                return;
            }
        }

        error.setText(" ");
        frame.loginSucceeded(user);
    }
}
