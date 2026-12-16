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
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;

public class LoginPanel extends JPanel {
    private final MainFrame frame;
    private final LedgerController controller;
    private final JComboBox<User.Role> role = new JComboBox<>(User.Role.values());
    private final JTextField username = new JTextField();
    private final JPasswordField password = new JPasswordField();
    private final JLabel error = new JLabel(" ");

    public LoginPanel(MainFrame frame, LedgerController controller) {
        this.frame = frame;
        this.controller = controller;
        setLayout(new GridBagLayout());
        setBackground(UiTheme.LIGHT_GREEN);
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        JPanel card = new JPanel(new BorderLayout(0, 20));
        card.setPreferredSize(new Dimension(460, 390));
        card.setBackground(UiTheme.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER),
                BorderFactory.createEmptyBorder(28, 32, 28, 32)));
        JPanel fields = new JPanel(new GridLayout(8, 1, 0, 7));
        fields.setBackground(UiTheme.WHITE);
        JLabel title = UiSupport.heading("Sign in");
        fields.add(title);
        fields.add(label("Role"));
        fields.add(role);
        fields.add(label("Username"));
        fields.add(username);
        fields.add(label("Password"));
        fields.add(password);
        error.setFont(UiTheme.SMALL);
        error.setForeground(new java.awt.Color(0xB71C1C));
        fields.add(error);
        role.setFont(UiTheme.BODY);
        username.setFont(UiTheme.BODY);
        password.setFont(UiTheme.BODY);
        username.setColumns(20);
        password.setColumns(20);
        JPanel actions = new JPanel(new GridLayout(1, 3, 10, 0));
        actions.setBackground(UiTheme.WHITE);
        JButton back = UiSupport.button("Back");
        back.setBackground(UiTheme.MUTED);
        back.addActionListener(event -> frame.showHome());
        JButton clear = UiSupport.button("Clear");
        clear.setBackground(UiTheme.MUTED);
        clear.addActionListener(event -> clearForm());
        JButton signIn = UiSupport.button("Sign in");
        signIn.addActionListener(event -> login());
        actions.add(back);
        actions.add(clear);
        actions.add(signIn);
        card.add(fields, BorderLayout.CENTER);
        card.add(actions, BorderLayout.SOUTH);
        wrapper.add(card, BorderLayout.CENTER);
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.weightx = 1;
        add(wrapper, constraints);
    }

    public void prepare(User.Role selectedRole) {
        role.setSelectedItem(selectedRole);
        clearForm();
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
        String enteredUsername = username.getText().trim();
        String enteredPassword = new String(password.getPassword());
        User.Role selectedRole = (User.Role) role.getSelectedItem();
        if (enteredUsername.isEmpty() || enteredPassword.isEmpty() || selectedRole == null) {
            error.setText("Select a role and enter both username and password.");
            return;
        }
        User user = controller.authenticate(enteredUsername, enteredPassword, selectedRole);
        if (user == null) {
            error.setText("Incorrect username, password, or selected role.");
            return;
        }
        error.setText(" ");
        frame.loginSucceeded(user);
    }
}
