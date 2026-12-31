package controller;

import model.CollectionRecord;
import model.DataStore;
import model.Farmer;
import model.LedgerFileStore;
import model.Payment;
import model.SeedData;
import model.TeaGrade;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.Queue;

public final class LedgerFileStoreTest {
    private LedgerFileStoreTest() { }

    public static void main(String[] args) throws IOException {
        Path directory = Files.createTempDirectory("ledger-file-store-test-");
        Path snapshot = directory.resolve("ledger.properties");
        Path malformed = directory.resolve("malformed.properties");
        Path version = directory.resolve("version.properties");
        Path invalidRelationship = directory.resolve("invalid-relationship.properties");
        Path legacyVersionTwo = directory.resolve("legacy-version-two.properties");
        Path duplicate = directory.resolve("duplicate.properties");
        Path invalidCount = directory.resolve("invalid-count.properties");
        Path invalidNumber = directory.resolve("invalid-number.properties");
        Path invalidDate = directory.resolve("invalid-date.properties");
        Path missing = directory.resolve("missing.properties");
        Path emptyGrades = directory.resolve("empty-grades.properties");
        Path migrationSnapshot = directory.resolve("migration-v2-source.properties");
        Path versionOne = directory.resolve("version-one.properties");
        try {
            verifySeededRoundTrip(snapshot.toFile());
            verifyEmptyGradeSlots(emptyGrades.toFile());
            verifyChangedSnapshot(snapshot.toFile());
            verifyNullStoreRejectedWithoutChangingSnapshot(snapshot.toFile());
            verifyInvalidDestinationProducesIOException(snapshot);
            verifyVersionOneLoadAndMigration(migrationSnapshot, versionOne);
            verifyVersionTwoRejectsLegacyProperties(snapshot, legacyVersionTwo);
            verifyInvalidFiles(snapshot, malformed, version, invalidRelationship,
                    duplicate, invalidCount, invalidNumber, invalidDate, missing);
            System.out.println("Ledger file store checks passed.");
        } finally {
            deleteTree(directory);
        }
    }

    private static void verifySeededRoundTrip(File snapshot) throws IOException {
        DataStore original = new DataStore();
        SeedData.load(original);
        LedgerFileStore.save(original, snapshot);

        String savedText = Files.readString(snapshot.toPath());
        check(savedText.contains("format.name=ILAM_TEA_LEDGER"), "saved format name");
        check(savedText.contains("format.version=2"), "saved format version is 2");
        check(!savedText.contains("password=1234") && !savedText.contains("password=admin123"),
                "saved file does not contain plaintext passwords");
        Properties savedProperties = readProperties(snapshot.toPath());
        check(!savedProperties.containsKey("users.count"),
                "version 2 file has no users.count property");
        check(!hasLegacyCredentialProperty(savedProperties),
                "version 2 file has no user or credential properties");

        DataStore restored = LedgerFileStore.load(snapshot);
        verifyLedgerDataMatches(original, restored, "seeded round trip");

        int paidCount = 0;
        int unpaidCount = 0;
        for (CollectionRecord record : restored.getCollectionRecords()) {
            if (record.isPaid()) paidCount++;
            else unpaidCount++;
        }
        check(paidCount > 0 && unpaidCount > 0,
                "both paid and unpaid collection records restored");
    }

    private static void verifyEmptyGradeSlots(File snapshot) throws IOException {
        DataStore original = new DataStore();
        original.setGrade(2, new TeaGrade("Sparse Grade", 42));
        LedgerFileStore.save(original, snapshot);
        TeaGrade[] grades = LedgerFileStore.load(snapshot).getGrades();
        check(grades[0] == null && grades[1] == null && grades[2] != null && grades[3] == null
                        && grades[2].getGradeName().equals("Sparse Grade")
                        && sameDouble(grades[2].getRatePerKg(), 42),
                "empty grade slots and original grade index are preserved");
    }

    private static void verifyChangedSnapshot(File snapshot) throws IOException {
        DataStore changed = LedgerFileStore.load(snapshot);
        check(changed.updateGradeRate("Premium", 99.5), "changed grade rate");
        changed.addFarmer(new Farmer("F013", "New Farmer", "9812345613", "Ilam", "2026-04-01"));
        changed.addCollectionRecord(new CollectionRecord(
                "C057", "F013", "Premium", 2.5, 88.75, "2026-04-02", false));
        LedgerFileStore.save(changed, snapshot);

        DataStore reloaded = LedgerFileStore.load(snapshot);
        check(reloaded.getFarmers().size() == 13
                        && findFarmer(reloaded, "F013").getFullName().equals("New Farmer"),
                "changed farmer snapshot reloads");
        check(sameDouble(reloaded.getGrades()[0].getRatePerKg(), 99.5),
                "changed current grade rate reloads");
        CollectionRecord appended = reloaded.getCollectionRecords().get(56);
        check(appended.getRecordId().equals("C057")
                        && sameDouble(appended.getRateAtTime(), 88.75)
                        && sameDouble(appended.getAmount(), 221.875),
                "changed collection snapshot reloads with its historical rate");
    }

    private static void verifyNullStoreRejectedWithoutChangingSnapshot(File snapshot) throws IOException {
        byte[] before = Files.readAllBytes(snapshot.toPath());
        try {
            LedgerFileStore.save(null, snapshot);
        } catch (IOException expected) {
            check(Arrays.equals(before, Files.readAllBytes(snapshot.toPath())),
                    "failed save preserves the existing snapshot");
            return;
        }
        throw new IllegalStateException("Failed: expected IOException when saving a null data store");
    }

    private static void verifyInvalidDestinationProducesIOException(Path snapshot) throws IOException {
        byte[] before = Files.readAllBytes(snapshot);
        Path regularFile = Files.createTempFile(snapshot.getParent(), "ledger-file-store-blocker-", ".tmp");
        try {
            check(Files.isRegularFile(regularFile), "invalid destination parent is a regular file");
            DataStore validStore = new DataStore();
            SeedData.load(validStore);
            File destination = regularFile.resolve("ledger.properties").toFile();
            try {
                LedgerFileStore.save(validStore, destination);
            } catch (IOException expected) {
                check(Arrays.equals(before, Files.readAllBytes(snapshot)),
                        "filesystem save failure preserves the existing snapshot");
                return;
            }
            throw new IllegalStateException("Failed: expected IOException for a destination inside a regular file");
        } finally {
            Files.deleteIfExists(regularFile);
        }
    }

    private static void verifyVersionOneLoadAndMigration(Path v2Source, Path versionOne) throws IOException {
        DataStore expected = new DataStore();
        SeedData.load(expected);
        check(expected.updateGradeRate("Premium", 123.45), "migration source grade rate changed");
        expected.addFarmer(new Farmer("F013", "Migration Farmer", "9812345613",
                "Ilam", "2026-04-01"));
        expected.addCollectionRecord(new CollectionRecord(
                "C057", "F013", "Premium", 2.5, 123.45, "2026-04-02", false));
        LedgerFileStore.save(expected, v2Source.toFile());

        Properties legacyProperties = readProperties(v2Source);
        legacyProperties.setProperty("format.version", "1");
        legacyProperties.setProperty("users.count", "not-a-number");
        legacyProperties.setProperty("user.0.username", "admin");
        legacyProperties.setProperty("user.0.salt", "not-base64!");
        legacyProperties.setProperty("user.0.hash", "%%%not-base64%%%");
        legacyProperties.setProperty("user.0.password", "legacy-password");
        legacyProperties.setProperty("user.0.pin", "1234");
        legacyProperties.setProperty("user.0.role", "NOT_A_ROLE");
        legacyProperties.setProperty("user.0.linkedFarmerId.present", "not-a-boolean");
        writeProperties(versionOne, legacyProperties);
        byte[] originalVersionOneBytes = Files.readAllBytes(versionOne);

        DataStore loaded = LedgerFileStore.load(versionOne.toFile());
        verifyLedgerDataMatches(expected, loaded, "version 1 load");
        check(Arrays.equals(originalVersionOneBytes, Files.readAllBytes(versionOne)),
                "loading version 1 does not modify the file");
        check("1".equals(readProperties(versionOne).getProperty("format.version")),
                "loaded version 1 file remains version 1 until startup migration");

        DataStore migrated = LedgerFileStore.loadAndMigrate(versionOne.toFile());
        verifyLedgerDataMatches(expected, migrated, "version 1 migration");
        Properties migratedProperties = readProperties(versionOne);
        check("2".equals(migratedProperties.getProperty("format.version")),
                "version 1 migration rewrites the file as version 2");
        check(!migratedProperties.containsKey("users.count"),
                "migrated file has no users.count property");
        check(!hasLegacyCredentialProperty(migratedProperties),
                "migrated file has no legacy user or credential properties");
        check(!migratedProperties.containsValue("legacy-password")
                        && !migratedProperties.containsValue("1234")
                        && !migratedProperties.containsValue("not-base64!"),
                "migrated file preserves no legacy credential values");
        check(!Arrays.equals(originalVersionOneBytes, Files.readAllBytes(versionOne)),
                "migration replaces the old version 1 content with a version 2 file");
    }

    private static void verifyVersionTwoRejectsLegacyProperties(Path snapshot, Path target)
            throws IOException {
        String[] legacyKeys = {
                "users.count",
                "user.0.username",
                "user.0.salt",
                "user.0.hash",
                "user.0.password",
                "user.0.pin",
                "salt",
                "hash",
                "password",
                "pin"
        };
        for (String legacyKey : legacyKeys) {
            Properties properties = readProperties(snapshot);
            properties.setProperty(legacyKey, "unexpected");
            writeProperties(target, properties);
            expectIOException("version 2 rejects legacy property " + legacyKey,
                    () -> LedgerFileStore.load(target.toFile()));
        }
    }

    private static void verifyInvalidFiles(Path snapshot, Path malformed, Path version,
                                           Path invalidRelationship, Path duplicate,
                                           Path invalidCount, Path invalidNumber,
                                           Path invalidDate, Path missing) throws IOException {
        expectIOException("missing file", () -> LedgerFileStore.load(missing.toFile()));

        Files.writeString(malformed, "format.name=ILAM_TEA_LEDGER\nformat.version=\\uZZZZ\n");
        expectIOException("malformed Properties data", () -> LedgerFileStore.load(malformed.toFile()));

        Properties properties = readProperties(snapshot);
        properties.setProperty("format.version", "3");
        writeProperties(version, properties);
        expectIOException("unsupported version", () -> LedgerFileStore.load(version.toFile()));

        properties = readProperties(snapshot);
        properties.setProperty("collection.0.farmerId", "F999");
        writeProperties(invalidRelationship, properties);
        expectIOException("invalid collection relationship", () -> LedgerFileStore.load(invalidRelationship.toFile()));

        properties = readProperties(snapshot);
        properties.setProperty("collection.1.id", properties.getProperty("collection.0.id"));
        writeProperties(duplicate, properties);
        expectIOException("duplicate collection IDs", () -> LedgerFileStore.load(duplicate.toFile()));

        properties = readProperties(snapshot);
        properties.setProperty("farmers.count", "12");
        writeProperties(invalidCount, properties);
        expectIOException("record count mismatch", () -> LedgerFileStore.load(invalidCount.toFile()));

        properties = readProperties(snapshot);
        properties.setProperty("collection.0.weight", "NaN");
        writeProperties(invalidNumber, properties);
        expectIOException("invalid numeric value", () -> LedgerFileStore.load(invalidNumber.toFile()));

        properties = readProperties(snapshot);
        properties.setProperty("collection.0.date", "2026-02-31");
        writeProperties(invalidDate, properties);
        expectIOException("invalid date", () -> LedgerFileStore.load(invalidDate.toFile()));

        properties = readProperties(snapshot);
        properties.remove("farmer.0.phone");
        writeProperties(invalidRelationship, properties);
        expectIOException("missing required property", () -> LedgerFileStore.load(invalidRelationship.toFile()));
    }

    private static void verifyLedgerDataMatches(DataStore expected, DataStore actual, String context) {
        check(actual.getFarmers().size() == expected.getFarmers().size(),
                context + " farmer count");
        for (Farmer farmer : expected.getFarmers()) {
            Farmer restored = findFarmer(actual, farmer.getFarmerId());
            check(restored != null
                            && restored.getFullName().equals(farmer.getFullName())
                            && restored.getPhone().equals(farmer.getPhone())
                            && restored.getVillageWard().equals(farmer.getVillageWard())
                            && restored.getJoinedDate().equals(farmer.getJoinedDate()),
                    context + " farmer fields: " + farmer.getFarmerId());
        }

        TeaGrade[] expectedGrades = expected.getGrades();
        TeaGrade[] actualGrades = actual.getGrades();
        check(expectedGrades.length == actualGrades.length, context + " grade slot count");
        for (int i = 0; i < expectedGrades.length; i++) {
            if (expectedGrades[i] == null) {
                check(actualGrades[i] == null, context + " empty grade slot " + i);
            } else {
                check(actualGrades[i] != null
                                && actualGrades[i].getGradeName().equals(expectedGrades[i].getGradeName())
                                && sameDouble(actualGrades[i].getRatePerKg(), expectedGrades[i].getRatePerKg()),
                        context + " grade slot " + i);
            }
        }

        List<CollectionRecord> expectedRecords = expected.getCollectionRecords();
        List<CollectionRecord> actualRecords = actual.getCollectionRecords();
        check(expectedRecords.size() == actualRecords.size(), context + " collection count");
        for (int i = 0; i < expectedRecords.size(); i++) {
            CollectionRecord left = expectedRecords.get(i);
            CollectionRecord right = actualRecords.get(i);
            check(left.getRecordId().equals(right.getRecordId())
                            && left.getFarmerId().equals(right.getFarmerId())
                            && left.getGradeName().equals(right.getGradeName())
                            && sameDouble(left.getWeightKg(), right.getWeightKg())
                            && sameDouble(left.getRateAtTime(), right.getRateAtTime())
                            && sameDouble(left.getAmount(), right.getAmount())
                            && left.getDate().equals(right.getDate())
                            && left.isPaid() == right.isPaid(),
                    context + " collection fields at " + i);
        }

        List<Payment> expectedPayments = expected.getPayments();
        List<Payment> actualPayments = actual.getPayments();
        check(expectedPayments.size() == actualPayments.size(), context + " payment count");
        for (int i = 0; i < expectedPayments.size(); i++) {
            Payment left = expectedPayments.get(i);
            Payment right = actualPayments.get(i);
            check(left.getPaymentId().equals(right.getPaymentId())
                            && left.getFarmerId().equals(right.getFarmerId())
                            && sameDouble(left.getTotalAmount(), right.getTotalAmount())
                            && left.getDate().equals(right.getDate())
                            && left.getMethod().equals(right.getMethod()),
                    context + " payment fields at " + i);
        }

        Queue<CollectionRecord> expectedRecent = expected.getRecentCollectionRecords();
        Queue<CollectionRecord> actualRecent = actual.getRecentCollectionRecords();
        check(expectedRecent.size() == actualRecent.size(), context + " recent queue size");
        for (CollectionRecord expectedRecord : expectedRecent) {
            CollectionRecord actualRecord = actualRecent.remove();
            check(expectedRecord.getRecordId().equals(actualRecord.getRecordId()),
                    context + " recent queue order");
        }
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

    private static Properties readProperties(Path path) throws IOException {
        Properties properties = new Properties();
        try (var input = Files.newInputStream(path)) {
            properties.load(input);
        }
        return properties;
    }

    private static void writeProperties(Path path, Properties properties) throws IOException {
        try (var output = Files.newOutputStream(path)) {
            properties.store(output, "test data");
        }
    }

    private static Farmer findFarmer(DataStore store, String farmerId) {
        for (Farmer farmer : store.getFarmers()) {
            if (farmer.getFarmerId().equals(farmerId)) return farmer;
        }
        return null;
    }

    private static boolean sameDouble(double first, double second) {
        return Double.compare(first, second) == 0;
    }

    private static void expectIOException(String name, IoOperation operation) {
        DataStore result = null;
        try {
            result = operation.load();
        } catch (IOException exception) {
            check(exception.getMessage() != null && !exception.getMessage().isBlank(),
                    name + " reports a meaningful error");
            check(result == null, name + " exposes no partially loaded store");
            return;
        }
        throw new IllegalStateException("Failed: expected IOException for " + name
                + (result == null ? "" : " but received a DataStore"));
    }

    private static void deleteTree(Path directory) throws IOException {
        try (var paths = Files.walk(directory)) {
            for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                Files.deleteIfExists(path);
            }
        }
    }

    private static void check(boolean condition, String name) {
        if (!condition) throw new IllegalStateException("Failed: " + name);
    }

    @FunctionalInterface
    private interface IoOperation {
        DataStore load() throws IOException;
    }
}
