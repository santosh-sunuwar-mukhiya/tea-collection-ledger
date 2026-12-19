package controller;

import model.DataStore;
import model.SeedData;
import view.MainFrame;

import javax.swing.SwingUtilities;

public class Main {
    public static void main(String[] args) {
        DataStore store = new DataStore();
        SeedData.load(store);
        LedgerController controller = new LedgerController(store);
        SwingUtilities.invokeLater(() -> new MainFrame(controller).setVisible(true));
    }
}
