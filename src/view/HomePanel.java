package view;

import controller.LedgerController;
import model.TeaGrade;
import model.User;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.Box;
import javax.swing.plaf.basic.BasicButtonUI;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;

public class HomePanel extends JPanel {
    private final MainFrame frame;
    private final LedgerController controller;
    private final javax.swing.table.DefaultTableModel ratesModel =
            UiSupport.model(new String[]{"Tea grade", "Rate per kg"});

    public HomePanel(MainFrame frame, LedgerController controller) {
        this.frame = frame;
        this.controller = controller;
        setLayout(new BorderLayout());
        setBackground(UiTheme.LIGHT_GREEN);
        add(createHero(), BorderLayout.NORTH);
        add(createContent(), BorderLayout.CENTER);
    }

    private JPanel createHero() {
        JPanel hero = new JPanel(new BorderLayout(20, 10));
        hero.setBackground(UiTheme.DARK_GREEN);
        hero.setBorder(BorderFactory.createEmptyBorder(24, 42, 24, 42));
        JPanel copy = new JPanel(new GridLayout(2, 1, 0, 6));
        copy.setOpaque(false);
        JLabel title = new JLabel("Ilam Tea Leaf Collection Ledger");
        title.setFont(UiTheme.HERO_TITLE);
        title.setForeground(UiTheme.WHITE);
        JLabel subtitle = new JLabel("A simpler, fairer way to track every leaf and every payment.");
        subtitle.setFont(UiTheme.BODY);
        subtitle.setForeground(UiTheme.PALE_TEXT);
        copy.add(title);
        copy.add(subtitle);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        actions.setOpaque(false);
        JButton admin = UiSupport.button("Admin Login");
        styleHomeAction(admin, UiTheme.ACCENT);
        admin.addActionListener(event -> frame.showLogin(User.Role.ADMIN));
        JButton farmer = UiSupport.button("Farmer Login");
        styleHomeAction(farmer, UiTheme.WHITE);
        farmer.addActionListener(event -> frame.showLogin(User.Role.FARMER));
        actions.add(admin);
        actions.add(farmer);
        hero.add(copy, BorderLayout.CENTER);
        hero.add(actions, BorderLayout.SOUTH);
        return hero;
    }

    private JPanel createContent() {
        JPanel content = new JPanel(new BorderLayout(18, 18));
        content.setBackground(UiTheme.LIGHT_GREEN);
        content.setBorder(BorderFactory.createEmptyBorder(32, 48, 42, 48));
        JPanel intro = new JPanel(new BorderLayout(0, 12));
        intro.setBackground(UiTheme.LIGHT_GREEN);
        JLabel heading = UiSupport.heading("Rooted in Ilam");
        JLabel text = new JLabel("<html><div style='width:620px;line-height:1.55'>From the misty gardens of Fikkal, Kanyam and Sri Antu to the tea growers of Ilam Bazaar, "
                + "Ilam's high hills produce some of Nepal's most distinctive tea. This ledger helps collection teams record daily leaf weights, "
                + "grade-based rates and transparent farmer payments.</div></html>");
        text.setFont(UiTheme.BODY);
        text.setForeground(UiTheme.TEXT);
        intro.add(heading, BorderLayout.NORTH);
        intro.add(text, BorderLayout.CENTER);

        JPanel rates = new JPanel(new BorderLayout(0, 10));
        rates.setBackground(UiTheme.WHITE);
        rates.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER),
                BorderFactory.createEmptyBorder(18, 20, 18, 20)));
        JLabel ratesTitle = new JLabel("Today's tea leaf rates");
        ratesTitle.setFont(UiTheme.BODY_BOLD);
        ratesTitle.setForeground(UiTheme.DARK_GREEN);
        rates.add(ratesTitle, BorderLayout.NORTH);
        rates.add(UiSupport.scroll(UiSupport.table(ratesModel)), BorderLayout.CENTER);

        JPanel sections = new JPanel();
        sections.setLayout(new javax.swing.BoxLayout(sections, javax.swing.BoxLayout.Y_AXIS));
        sections.setOpaque(false);
        intro.setAlignmentX(LEFT_ALIGNMENT);
        rates.setAlignmentX(LEFT_ALIGNMENT);
        sections.add(intro);
        sections.add(Box.createVerticalStrut(18));
        sections.add(rates);
        sections.add(Box.createVerticalGlue());
        content.add(sections, BorderLayout.NORTH);
        return content;
    }

    private void styleHomeAction(JButton button, java.awt.Color background) {
        button.setUI(new BasicButtonUI());
        button.setBackground(background);
        button.setForeground(UiTheme.DARK_GREEN);
        button.setOpaque(true);
        button.setContentAreaFilled(true);
        button.setBorderPainted(false);
        button.setPreferredSize(new Dimension(150, 44));
    }

    public void refreshRates() {
        ratesModel.setRowCount(0);
        for (TeaGrade grade : controller.getGrades()) {
            ratesModel.addRow(new Object[]{grade.getGradeName(), UiSupport.npr(grade.getRatePerKg())});
        }
    }
}
