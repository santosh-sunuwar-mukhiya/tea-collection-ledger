package controller;

import model.DataStore;
import model.LedgerFileStore;
import model.SeedData;
import model.TeaGrade;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

public final class MainStartupTest {
    private MainStartupTest() { }

    public static void main(String[] args) throws IOException {
        Path directory = Files.createTempDirectory("ledger-startup-test-");
        try {
            verifyMissingFileIsInitialized(directory.resolve("new-ledger.properties"));
            verifyExistingFileIsRestored(directory.resolve("saved-ledger.properties"));
            verifyCorruptedFileIsPreserved(directory.resolve("corrupted-ledger.properties"));
            verifyEmptyStoreIsNotReseeded(directory.resolve("empty-ledger.properties"));
            verifyInitializationSaveFailure(directory);
            System.out.println("Main startup checks passed.");
        } finally {
            deleteTree(directory);
        }
    }

    private static void verifyMissingFileIsInitialized(Path snapshot) throws IOException {
        check(Files.notExists(snapshot), "startup snapshot begins absent");

        DataStore initialized = Main.loadOrInitialize(snapshot.toFile());

        check(Files.isRegularFile(snapshot), "first startup saves a snapshot");
        checkSeedData(initialized, "returned startup store");
        checkSeedData(LedgerFileStore.load(snapshot.toFile()), "saved startup snapshot");
    }

    private static void verifyExistingFileIsRestored(Path snapshot) throws IOException {
        DataStore saved = new DataStore();
        SeedData.load(saved);
        check(saved.updateGradeRate("Premium", 123.45), "saved grade rate is changed");
        LedgerFileStore.save(saved, snapshot.toFile());
        byte[] originalBytes = Files.readAllBytes(snapshot);

        DataStore restored = Main.loadOrInitialize(snapshot.toFile());

        check(Double.compare(restored.getGrades()[0].getRatePerKg(), 123.45) == 0,
                "modified grade rate is restored");
        check(restored.getFarmers().size() == 12, "saved farmers are restored");
        check(Arrays.equals(originalBytes, Files.readAllBytes(snapshot)),
                "existing snapshot is not rewritten during startup");
    }

    private static void verifyCorruptedFileIsPreserved(Path snapshot) throws IOException {
        byte[] originalBytes = ("format.name=ILAM_TEA_LEDGER\n"
                + "format.version=\\uZZZZ\n").getBytes(StandardCharsets.ISO_8859_1);
        Files.write(snapshot, originalBytes);

        expectIOException(() -> Main.loadOrInitialize(snapshot.toFile()),
                "corrupted snapshot fails startup");
        check(Arrays.equals(originalBytes, Files.readAllBytes(snapshot)),
                "corrupted snapshot remains unchanged");
    }

    private static void verifyEmptyStoreIsNotReseeded(Path snapshot) throws IOException {
        LedgerFileStore.save(new DataStore(), snapshot.toFile());
        byte[] originalBytes = Files.readAllBytes(snapshot);

        DataStore restored = Main.loadOrInitialize(snapshot.toFile());

        check(restored.getFarmers().isEmpty(), "empty store has no seeded farmers");
        check(restored.getCollectionRecords().isEmpty(), "empty store has no seeded collections");
        check(restored.getPayments().isEmpty(), "empty store has no seeded payments");
        check(restored.getUsers().isEmpty(), "empty store has no seeded users");
        for (TeaGrade grade : restored.getGrades()) {
            check(grade == null, "empty store has no seeded grades");
        }
        check(Arrays.equals(originalBytes, Files.readAllBytes(snapshot)),
                "valid empty snapshot is not rewritten during startup");
    }

    private static void verifyInitializationSaveFailure(Path directory) throws IOException {
        Path blocker = Files.createTempFile(directory, "not-a-directory-", ".tmp");
        byte[] blockerBytes = Files.readAllBytes(blocker);
        Path invalidDestination = blocker.resolve("ledger.properties");
        expectIOException(() -> Main.loadOrInitialize(invalidDestination.toFile()),
                "initial snapshot save failure is propagated");
        check(Arrays.equals(blockerBytes, Files.readAllBytes(blocker)),
                "failed initialization does not change the blocking file");
    }

    private static void checkSeedData(DataStore store, String context) {
        check(store.getFarmers().size() == 12, context + " contains 12 demo farmers");
        check(store.getCollectionRecords().size() == 56, context + " contains 56 demo collections");
        TeaGrade[] grades = store.getGrades();
        check(grades.length == 4, context + " has four grade slots");
        double[] expectedRates = {90, 75, 60, 45};
        for (int i = 0; i < expectedRates.length; i++) {
            TeaGrade grade = grades[i];
            check(grade != null && Double.compare(grade.getRatePerKg(), expectedRates[i]) == 0,
                    context + " has expected demo grade rate " + i);
        }
        check(store.findUser("admin") != null, context + " contains the demo administrator");
    }

    private static void expectIOException(IoOperation operation, String name) {
        try {
            operation.run();
        } catch (IOException expected) {
            return;
        }
        throw new IllegalStateException("Failed: expected IOException for " + name);
    }

    private static void check(boolean condition, String name) {
        if (!condition) throw new IllegalStateException("Failed: " + name);
    }

    private static void deleteTree(Path directory) throws IOException {
        List<Path> paths;
        try (var walkPaths = Files.walk(directory)) {
            paths = walkPaths.sorted(Comparator.reverseOrder()).toList();
        }
        for (Path path : paths) {
            Files.deleteIfExists(path);
        }
    }

    @FunctionalInterface
    private interface IoOperation {
        void run() throws IOException;
    }
}
