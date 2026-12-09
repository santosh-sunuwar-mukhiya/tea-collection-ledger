package view;

import controller.LedgerController;
import model.User;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.GridLayout;

public class LoginPanel extends JPanel {
    private final MainFrame frame;
    private final LedgerController controller;
    private final JComboBox<User.Role> role = new JComboBox<>(User.Role.values());
    private final JTextField username = new JTextField();
    private final JPasswordField password = new JPasswordField();

    public LoginPanel(MainFrame frame, LedgerController controller) {
        this.frame = frame;
        this.controller = controller;
        setLayout(new GridLayout(1, 1));
        setBackground(UiTheme.LIGHT_GREEN);
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.setBorder(BorderFactory.createEmptyBorder(60, 300, 70, 300));
        JPanel card = new JPanel(new BorderLayout(0, 20));
        card.setBackground(UiTheme.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER),
                BorderFactory.createEmptyBorder(28, 32, 28, 32)));
        JPanel fields = new JPanel(new GridLayout(7, 1, 0, 7));
        fields.setBackground(UiTheme.WHITE);
        JLabel title = UiSupport.heading("Sign in");
        fields.add(title);
        fields.add(label("Role"));
        fields.add(role);
        fields.add(label("Username"));
        fields.add(username);
        fields.add(label("Password"));
        fields.add(password);
        role.setFont(UiTheme.BODY);
        username.setFont(UiTheme.BODY);
        password.setFont(UiTheme.BODY);
        JPanel actions = new JPanel(new GridLayout(1, 2, 10, 0));
        actions.setBackground(UiTheme.WHITE);
        JButton back = UiSupport.button("Back");
        back.setBackground(UiTheme.MUTED);
        back.addActionListener(event -> frame.showHome());
        JButton signIn = UiSupport.button("Sign in");
        signIn.addActionListener(event -> login());
        actions.add(back);
        actions.add(signIn);
        card.add(fields, BorderLayout.CENTER);
        card.add(actions, BorderLayout.SOUTH);
        wrapper.add(card, BorderLayout.CENTER);
        add(wrapper);
    }

    public void prepare(User.Role selectedRole) {
        role.setSelectedItem(selectedRole);
        username.setText("");
        password.setText("");
    }

    private JLabel label(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UiTheme.BODY_BOLD);
        label.setForeground(UiTheme.TEXT);
        return label;
    }

    private void login() {
        String enteredUsername = username.getText().trim();
        String enteredPassword = new String(password.getPassword());
        if (enteredUsername.isEmpty() || enteredPassword.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Enter both username and password.", "Missing details",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }
        User user = controller.authenticate(enteredUsername, enteredPassword, (User.Role) role.getSelectedItem());
        if (user == null) {
            JOptionPane.showMessageDialog(this, "Incorrect username, password, or selected role.",
                    "Sign-in failed", JOptionPane.ERROR_MESSAGE);
            return;
        }
        frame.loginSucceeded(user);
    }
}
