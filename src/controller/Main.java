package controller;

import model.DataStore;
import model.LedgerFileStore;
import model.SeedData;
import view.MainFrame;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.io.File;
import java.io.IOException;
import java.nio.file.InvalidPathException;
import java.nio.file.Files;
import java.nio.file.Path;

public class Main {
    public static void main(String[] args) {
        DataStore store;
        File persistenceFile;
        try {
            persistenceFile = defaultPersistenceFile();
            store = loadOrInitialize(persistenceFile);
        } catch (IOException exception) {
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(
                    null,
                    "The ledger could not be loaded or initialized.\n" + exception.getMessage(),
                    "Startup Error",
                    JOptionPane.ERROR_MESSAGE));
            return;
        }

        LedgerController controller = new LedgerController(store, persistenceFile);
        SwingUtilities.invokeLater(() -> new MainFrame(controller).setVisible(true));
    }

    static DataStore loadOrInitialize(File persistenceFile) throws IOException {
        if (persistenceFile == null) throw new IOException("Persistence file is required.");

        Path path;
        try {
            path = persistenceFile.toPath();
        } catch (InvalidPathException exception) {
            throw new IOException("Invalid ledger persistence path: " + persistenceFile, exception);
        }

        if (Files.exists(path)) return LedgerFileStore.loadAndMigrate(persistenceFile);
        if (!Files.notExists(path)) {
            throw new IOException("Unable to determine whether the ledger file exists: " + persistenceFile);
        }

        DataStore store = new DataStore();
        SeedData.load(store);
        LedgerFileStore.save(store, persistenceFile);
        return store;
    }

    private static File defaultPersistenceFile() throws IOException {
        String userHome;
        try {
            userHome = System.getProperty("user.home");
        } catch (SecurityException exception) {
            throw new IOException("Unable to access the user.home property.", exception);
        }
        if (userHome == null || userHome.isBlank()) {
            throw new IOException("The user.home property is unavailable or empty.");
        }

        try {
            File homeDirectory = new File(userHome);
            if (!homeDirectory.isAbsolute()) {
                throw new IOException("The user.home property must be an absolute path.");
            }
            File persistenceFile = new File(userHome + "/IlamTeaLedger/ledger.properties");
            persistenceFile.toPath();
            return persistenceFile;
        } catch (InvalidPathException exception) {
            throw new IOException("The user.home property is not a valid path.", exception);
        }
    }
}
