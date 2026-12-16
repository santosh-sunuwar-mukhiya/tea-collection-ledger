package view;

import controller.LedgerController;
import data.DataStore;
import data.SeedData;
import model.User;

import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.CardLayout;

public class MainFrame extends JFrame {
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel cards = new JPanel(cardLayout);
    private final LedgerController controller;
    private final HomePanel homePanel;
    private final LoginPanel loginPanel;
    private final FarmerDashboardPanel farmerDashboardPanel;
    private final AdminDashboardPanel adminDashboardPanel;

    public MainFrame() {
        super("Ilam Tea Leaf Collection Ledger");
        DataStore store = new DataStore();
        SeedData.load(store);
        controller = new LedgerController(store);
        homePanel = new HomePanel(this, controller);
        loginPanel = new LoginPanel(this, controller);
        farmerDashboardPanel = new FarmerDashboardPanel(this, controller);
        adminDashboardPanel = new AdminDashboardPanel(this, controller);
        cards.add(homePanel, "home");
        cards.add(loginPanel, "login");
        cards.add(adminDashboardPanel, "admin");
        cards.add(farmerDashboardPanel, "farmer");
        setContentPane(cards);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1100, 700);
        setMinimumSize(new java.awt.Dimension(900, 600));
        setLocationRelativeTo(null);
        showHome();
    }

    public LedgerController getController() { return controller; }

    public void showHome() {
        homePanel.refreshRates();
        cardLayout.show(cards, "home");
    }

    public void showLogin(User.Role role) {
        loginPanel.prepare(role);
        cardLayout.show(cards, "login");
    }

    public void loginSucceeded(User user) {
        if (!controller.isAuthenticated(user)) {
            showHome();
            return;
        }
        if (user.getRole() == User.Role.ADMIN) {
            adminDashboardPanel.refreshAll();
            cardLayout.show(cards, "admin");
        } else {
            farmerDashboardPanel.showFarmer(user.getLinkedFarmerId());
            cardLayout.show(cards, "farmer");
        }
    }

    public void logout() {
        controller.logout();
        showHome();
    }

    public static void launch() {
        SwingUtilities.invokeLater(() -> new MainFrame().setVisible(true));
    }
}
