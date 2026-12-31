package view;

import controller.LedgerController;
import model.TeaGrade;
import model.User;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;

public class HomePanel extends JPanel {
    private final MainFrame frame;
    private final LedgerController controller;
    private final DefaultTableModel ratesModel =
            UiSupport.model(new String[]{"Tea grade", "Rate per kg"});

    public HomePanel(MainFrame frame, LedgerController controller) {
        this.frame = frame;
        this.controller = controller;
        setLayout(new BorderLayout());
        setBackground(UiTheme.BACKGROUND);
        add(createHero(), BorderLayout.NORTH);
        add(createContentScroll(), BorderLayout.CENTER);
    }

    private JPanel createHero() {
        JPanel hero = new JPanel(new BorderLayout(24, 0));
        hero.setBackground(UiTheme.PRIMARY);
        hero.setBorder(BorderFactory.createEmptyBorder(28, 36, 28, 36));

        JPanel copy = new JPanel(new GridLayout(2, 1, 0, 6));
        copy.setOpaque(false);
        JLabel title = new JLabel("Ilam Tea Leaf Collection Ledger");
        title.setFont(UiTheme.HERO_TITLE);
        title.setForeground(UiTheme.SURFACE);
        JLabel subtitle = new JLabel("A simpler, fairer way to track every leaf and every payment.");
        subtitle.setFont(UiTheme.BODY);
        subtitle.setForeground(UiTheme.PALE_TEXT);
        copy.add(title);
        copy.add(subtitle);

        JPanel actionButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actionButtons.setOpaque(false);
        JButton admin = UiSupport.onDarkButton("Admin Login");
        admin.addActionListener(event -> frame.showLogin(User.Role.ADMIN));
        JButton farmer = UiSupport.onDarkSecondaryButton("Farmer Login");
        farmer.addActionListener(event -> frame.showLogin(User.Role.FARMER));
        actionButtons.add(admin);
        actionButtons.add(farmer);

        // GridBagLayout centres the button row vertically against the hero copy.
        JPanel actionArea = new JPanel(new GridBagLayout());
        actionArea.setOpaque(false);
        actionArea.add(actionButtons);

        hero.add(copy, BorderLayout.CENTER);
        hero.add(actionArea, BorderLayout.EAST);
        return hero;
    }

    private JScrollPane createContentScroll() {
        JScrollPane scroll = new JScrollPane(createContent());
        scroll.setBorder(null);
        scroll.getViewport().setBackground(UiTheme.BACKGROUND);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        return scroll;
    }

    private JPanel createContent() {
        JPanel content = new JPanel(new GridBagLayout());
        content.setBackground(UiTheme.BACKGROUND);
        content.setBorder(BorderFactory.createEmptyBorder(28, 36, 36, 36));

        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.gridy = 0;
        constraints.weightx = 1;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.anchor = GridBagConstraints.NORTHWEST;
        constraints.insets = new Insets(0, 0, UiTheme.SPACE_20, 0);
        content.add(createIntro(), constraints);

        constraints.gridy = 1;
        constraints.weighty = 1;
        constraints.fill = GridBagConstraints.NONE;
        constraints.anchor = GridBagConstraints.NORTHWEST;
        constraints.insets = new Insets(0, 0, 0, 0);
        content.add(createRatesCard(), constraints);
        return content;
    }

    private JPanel createIntro() {
        JPanel intro = new JPanel(new BorderLayout(0, UiTheme.SPACE_8));
        intro.setOpaque(false);
        JLabel text = new JLabel("<html><div style='width: 640px;'>From the misty gardens of Fikkal, Kanyam and Sri Antu "
                + "to the tea growers of Ilam Bazaar, Ilam's high hills produce some of Nepal's most distinctive tea. "
                + "This ledger helps collection teams record daily leaf weights, grade-based rates and "
                + "transparent farmer payments.</div></html>");
        text.setFont(UiTheme.BODY);
        text.setForeground(UiTheme.TEXT);
        intro.add(UiSupport.sectionTitle("Rooted in Ilam"), BorderLayout.NORTH);
        intro.add(text, BorderLayout.CENTER);
        return intro;
    }

    private JPanel createRatesCard() {
        JPanel rates = new JPanel(new BorderLayout(0, UiTheme.SPACE_12));
        rates.setBackground(UiTheme.SURFACE);
        rates.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER),
                BorderFactory.createEmptyBorder(16, 18, 16, 18)));

        JPanel header = new JPanel(new BorderLayout(0, 4));
        header.setOpaque(false);
        header.add(UiSupport.sectionTitle("Today's tea leaf rates"), BorderLayout.NORTH);
        header.add(UiSupport.mutedLabel("Current purchase rates per kilogram in NPR."), BorderLayout.SOUTH);
        rates.add(header, BorderLayout.NORTH);

        JTable ratesTable = UiSupport.table(ratesModel);
        UiSupport.alignColumn(ratesTable, 1, SwingConstants.RIGHT);
        UiSupport.setColumnWidths(ratesTable, 200, 150);
        rates.add(UiSupport.compactScroll(ratesTable, 4, 380), BorderLayout.CENTER);
        return rates;
    }

    public void refreshRates() {
        ratesModel.setRowCount(0);
        for (TeaGrade grade : controller.getGrades()) {
            ratesModel.addRow(new Object[]{grade.getGradeName(), UiSupport.npr(grade.getRatePerKg())});
        }
    }
}
