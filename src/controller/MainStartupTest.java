package controller;

import model.DataStore;
import model.LedgerFileStore;
import model.SeedData;
import model.TeaGrade;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;

public final class MainStartupTest {
    private MainStartupTest() { }

    public static void main(String[] args) throws IOException {
        Path directory = Files.createTempDirectory("ledger-startup-test-");
        try {
            verifyMissingFileIsInitialized(directory.resolve("new-ledger.properties"));
            verifyExistingFileIsRestored(directory.resolve("saved-ledger.properties"));
            verifyCorruptedFileIsPreserved(directory.resolve("corrupted-ledger.properties"));
            verifyEmptyStoreIsNotReseeded(directory.resolve("empty-ledger.properties"));
            verifyVersionOneMigrationAtStartup(directory.resolve("version-one-ledger.properties"));
            verifyFailedMigrationPreservesOriginal(directory);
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
        check("2".equals(readProperties(snapshot).getProperty("format.version")),
                "first startup saves format version 2");
        checkSeedData(initialized, "returned startup store");
        checkSeedData(LedgerFileStore.load(snapshot.toFile()), "saved startup snapshot");
    }

    private static void verifyExistingFileIsRestored(Path snapshot) throws IOException {
        DataStore saved = new DataStore();
        SeedData.load(saved);
        check(saved.updateGradeRate("Premium", 123.45), "saved grade rate is changed");
        LedgerFileStore.save(saved, snapshot.toFile());
        byte[] originalBytes = Files.readAllBytes(snapshot);
        check("2".equals(readProperties(snapshot).getProperty("format.version")),
                "existing snapshot is version 2");

        DataStore restored = Main.loadOrInitialize(snapshot.toFile());

        check(Double.compare(restored.getGrades()[0].getRatePerKg(), 123.45) == 0,
                "modified grade rate is restored");
        check(restored.getFarmers().size() == 12, "saved farmers are restored");
        check(Arrays.equals(originalBytes, Files.readAllBytes(snapshot)),
                "normal version 2 startup does not rewrite existing snapshot");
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
        for (TeaGrade grade : restored.getGrades()) {
            check(grade == null, "empty store has no seeded grades");
        }
        check(Arrays.equals(originalBytes, Files.readAllBytes(snapshot)),
                "valid empty snapshot is not rewritten during startup");
    }

    private static void verifyVersionOneMigrationAtStartup(Path snapshot) throws IOException {
        DataStore expected = new DataStore();
        SeedData.load(expected);
        check(expected.updateGradeRate("Premium", 111.5), "migration source grade rate is changed");
        expected.addFarmer(new model.Farmer("F013", "Migration Farmer", "9812345613",
                "Ilam", "2026-04-01"));
        writeVersionOneFile(snapshot, expected);
        byte[] versionOneBytes = Files.readAllBytes(snapshot);
        check("1".equals(readProperties(snapshot).getProperty("format.version")),
                "startup migration test begins with a version 1 file");

        DataStore restored = Main.loadOrInitialize(snapshot.toFile());

        check(restored.getFarmers().size() == 13
                        && restored.findFarmer("F013") != null
                        && restored.findFarmer("F013").getFullName().equals("Migration Farmer"),
                "version 1 migration preserves farmer data");
        check(Double.compare(restored.getGrades()[0].getRatePerKg(), 111.5) == 0,
                "version 1 migration preserves grade data");
        check(restored.getCollectionRecords().size() == 56,
                "version 1 migration preserves collection data");
        check(restored.getPayments().size() > 0,
                "version 1 migration preserves payment data");
        check(!Arrays.equals(versionOneBytes, Files.readAllBytes(snapshot)),
                "startup migration rewrites the version 1 file");
        Properties migrated = readProperties(snapshot);
        check("2".equals(migrated.getProperty("format.version")),
                "startup migration rewrites the file to version 2");
        check(!hasLegacyCredentialProperty(migrated),
                "startup migration removes legacy user and credential properties");
        check(!migrated.containsValue("legacy-secret")
                        && !migrated.containsValue("1234")
                        && !migrated.containsValue("not-base64!"),
                "startup migration does not copy legacy credential values");
    }

    private static void verifyFailedMigrationPreservesOriginal(Path directory) throws IOException {
        Path readOnlyDirectory = Files.createDirectory(directory.resolve("read-only-migration"));
        Path snapshot = readOnlyDirectory.resolve("ledger.properties");
        DataStore expected = new DataStore();
        SeedData.load(expected);
        writeVersionOneFile(snapshot, expected);
        byte[] originalBytes = Files.readAllBytes(snapshot);
        Set<PosixFilePermission> originalPermissions = Files.getPosixFilePermissions(readOnlyDirectory);
        try {
            Files.setPosixFilePermissions(readOnlyDirectory,
                    EnumSet.of(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_EXECUTE));
            expectIOException(() -> Main.loadOrInitialize(snapshot.toFile()),
                    "failed version 1 migration fails startup");
            check(Arrays.equals(originalBytes, Files.readAllBytes(snapshot)),
                    "failed migration preserves the original version 1 file");
            check("1".equals(readProperties(snapshot).getProperty("format.version")),
                    "failed migration does not partially rewrite the version marker");
        } finally {
            Files.setPosixFilePermissions(readOnlyDirectory, originalPermissions);
        }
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

    private static void writeVersionOneFile(Path path, DataStore store) throws IOException {
        LedgerFileStore.save(store, path.toFile());
        Properties properties = readProperties(path);
        properties.setProperty("format.version", "1");
        properties.setProperty("users.count", "not-a-number");
        properties.setProperty("user.0.username", "admin");
        properties.setProperty("user.0.salt", "not-base64!");
        properties.setProperty("user.0.hash", "%%%not-base64%%%");
        properties.setProperty("user.0.password", "legacy-secret");
        properties.setProperty("user.0.pin", "1234");
        properties.setProperty("user.0.role", "NOT_A_ROLE");
        properties.setProperty("user.0.linkedFarmerId.present", "not-a-boolean");
        try (var output = Files.newOutputStream(path)) {
            properties.store(output, "legacy test data");
        }
    }

    private static Properties readProperties(Path path) throws IOException {
        Properties properties = new Properties();
        try (var input = Files.newInputStream(path)) {
            properties.load(input);
        }
        return properties;
    }

    private static boolean hasLegacyCredentialProperty(Properties properties) {
        for (String key : properties.stringPropertyNames()) {
            String lowerKey = key.toLowerCase(Locale.ROOT);
            if (lowerKey.equals("users.count")
                    || lowerKey.startsWith("users.")
                    || lowerKey.startsWith("user.")
                    || lowerKey.contains("password")
                    || lowerKey.contains("salt")
                    || lowerKey.contains("hash")
                    || lowerKey.equals("pin")
                    || lowerKey.startsWith("pin.")
                    || lowerKey.endsWith(".pin")) {
                return true;
            }
        }
        return false;
    }

    private static void checkSeedData(DataStore store, String context) {
        check(store.getFarmers().size() == 12, context + " contains 12 demo farmers");
        check(store.getCollectionRecords().size() == 56, context + " contains 56 demo collections");
        check(!store.getPayments().isEmpty(), context + " contains demo payments");
        TeaGrade[] grades = store.getGrades();
        check(grades.length == 4, context + " has four grade slots");
        double[] expectedRates = {90, 75, 60, 45};
        for (int i = 0; i < expectedRates.length; i++) {
            TeaGrade grade = grades[i];
            check(grade != null && Double.compare(grade.getRatePerKg(), expectedRates[i]) == 0,
                    context + " has expected demo grade rate " + i);
        }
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
