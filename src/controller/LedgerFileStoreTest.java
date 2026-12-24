package controller;

import model.CollectionRecord;
import model.DataStore;
import model.Farmer;
import model.LedgerFileStore;
import model.Payment;
import model.SeedData;
import model.TeaGrade;
import model.User;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.List;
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
        Path invalidCredentials = directory.resolve("invalid-credentials.properties");
        Path duplicate = directory.resolve("duplicate.properties");
        Path invalidCount = directory.resolve("invalid-count.properties");
        Path invalidNumber = directory.resolve("invalid-number.properties");
        Path invalidDate = directory.resolve("invalid-date.properties");
        Path missing = directory.resolve("missing.properties");
        Path emptyGrades = directory.resolve("empty-grades.properties");
        try {
            verifySeededRoundTrip(snapshot.toFile());
            verifyEmptyGradeSlots(emptyGrades.toFile());
            verifyChangedSnapshot(snapshot.toFile());
            verifyNullStoreRejectedWithoutChangingSnapshot(snapshot.toFile());
            verifyInvalidDestinationProducesIOException(snapshot);
            verifyInvalidFiles(snapshot, malformed, version, invalidRelationship,
                    invalidCredentials, duplicate, invalidCount, invalidNumber, invalidDate, missing);
            System.out.println("Ledger file store checks passed.");
        } finally {
            Files.deleteIfExists(snapshot);
            Files.deleteIfExists(malformed);
            Files.deleteIfExists(version);
            Files.deleteIfExists(invalidRelationship);
            Files.deleteIfExists(invalidCredentials);
            Files.deleteIfExists(duplicate);
            Files.deleteIfExists(invalidCount);
            Files.deleteIfExists(invalidNumber);
            Files.deleteIfExists(invalidDate);
            Files.deleteIfExists(emptyGrades);
            Files.deleteIfExists(directory);
        }
    }

    private static void verifySeededRoundTrip(File snapshot) throws IOException {
        DataStore original = new DataStore();
        SeedData.load(original);
        LedgerFileStore.save(original, snapshot);

        String savedText = Files.readString(snapshot.toPath());
        check(savedText.contains("format.name=ILAM_TEA_LEDGER"), "saved format name");
        check(savedText.contains("format.version=1"), "saved format version");
        check(!savedText.contains("password=1234") && !savedText.contains("password=admin123"),
                "saved file does not contain plaintext passwords");
        Properties credentials = readProperties(snapshot.toPath());
        check(!credentials.containsKey("user.0.password")
                        && !credentials.containsValue("1234")
                        && !credentials.containsValue("admin123"),
                "passwords are not stored as credential properties");
        byte[] encodedSalt = Base64.getDecoder().decode(credentials.getProperty("user.0.salt"));
        byte[] encodedHash = Base64.getDecoder().decode(credentials.getProperty("user.0.hash"));
        check(encodedSalt.length == 16 && encodedHash.length == 32,
                "saved file contains Base64-encoded salt and password hash");

        DataStore restored = LedgerFileStore.load(snapshot);
        check(restored.getFarmers().size() == original.getFarmers().size(), "farmer count restored");
        for (Farmer farmer : original.getFarmers()) {
            Farmer actual = findFarmer(restored, farmer.getFarmerId());
            check(actual != null
                            && actual.getFullName().equals(farmer.getFullName())
                            && actual.getPhone().equals(farmer.getPhone())
                            && actual.getVillageWard().equals(farmer.getVillageWard())
                            && actual.getJoinedDate().equals(farmer.getJoinedDate()),
                    "farmer fields restored: " + farmer.getFarmerId());
        }

        TeaGrade[] originalGrades = original.getGrades();
        TeaGrade[] restoredGrades = restored.getGrades();
        check(originalGrades.length == restoredGrades.length, "grade array length restored");
        double[] expectedRates = {90, 75, 60, 45};
        for (int i = 0; i < originalGrades.length; i++) {
            check(originalGrades[i].getGradeName().equals(restoredGrades[i].getGradeName())
                            && sameDouble(originalGrades[i].getRatePerKg(),
                            restoredGrades[i].getRatePerKg())
                            && sameDouble(restoredGrades[i].getRatePerKg(), expectedRates[i]),
                    "grade slot, name, and rate restored: " + i);
        }
        check(restoredGrades[0].getGradeName().equals("Premium")
                        && restoredGrades[1].getGradeName().equals("Grade A")
                        && restoredGrades[2].getGradeName().equals("Grade B")
                        && restoredGrades[3].getGradeName().equals("Grade C"),
                "four seeded grade names restored");

        List<CollectionRecord> originalRecords = original.getCollectionRecords();
        List<CollectionRecord> restoredRecords = restored.getCollectionRecords();
        check(restoredRecords.size() == originalRecords.size(), "collection count restored");
        int paidCount = 0;
        int unpaidCount = 0;
        for (int i = 0; i < originalRecords.size(); i++) {
            CollectionRecord expected = originalRecords.get(i);
            CollectionRecord actual = restoredRecords.get(i);
            check(actual.getRecordId().equals(expected.getRecordId())
                            && actual.getFarmerId().equals(expected.getFarmerId())
                            && actual.getGradeName().equals(expected.getGradeName())
                            && actual.getDate().equals(expected.getDate()),
                    "collection fields and insertion order restored at " + i);
            check(sameDouble(actual.getWeightKg(), expected.getWeightKg())
                            && sameDouble(actual.getRateAtTime(), expected.getRateAtTime())
                            && sameDouble(actual.getAmount(), expected.getAmount()),
                    "historical rate and calculated amount restored at " + i);
            check(actual.isPaid() == expected.isPaid(), "paid status restored at " + i);
            if (actual.isPaid()) paidCount++;
            else unpaidCount++;
        }
        check(paidCount > 0 && unpaidCount > 0, "both paid and unpaid collection records restored");

        List<Payment> originalPayments = original.getPayments();
        List<Payment> restoredPayments = restored.getPayments();
        check(restoredPayments.size() == originalPayments.size(), "payment count restored");
        for (int i = 0; i < originalPayments.size(); i++) {
            Payment expected = originalPayments.get(i);
            Payment actual = restoredPayments.get(i);
            check(actual.getPaymentId().equals(expected.getPaymentId())
                            && actual.getFarmerId().equals(expected.getFarmerId())
                            && actual.getDate().equals(expected.getDate())
                            && actual.getMethod().equals(expected.getMethod())
                            && sameDouble(actual.getTotalAmount(), expected.getTotalAmount()),
                    "payment fields and amount restored: " + expected.getPaymentId());
        }

        check(restored.getUsers().size() == original.getUsers().size(), "user count restored");
        for (User expected : original.getUsers().values()) {
            User actual = restored.findUser(expected.getUsername());
            check(actual != null && actual.getRole() == expected.getRole()
                            && equalNullable(actual.getLinkedFarmerId(), expected.getLinkedFarmerId()),
                    "user role and farmer link restored: " + expected.getUsername());
        }
        check(restored.findUser("admin").passwordMatches("admin123"),
                "admin password authenticates after restoration");
        for (int i = 1; i <= 12; i++) {
            String username = String.format("F%03d", i);
            User user = restored.findUser(username);
            check(user != null && user.passwordMatches("1234"),
                    "farmer password authenticates after restoration: " + username);
        }

        Queue<CollectionRecord> recent = restored.getRecentCollectionRecords();
        check(recent.size() == 5, "recent queue reconstructed with five records");
        for (int i = 0; i < recent.size(); i++) {
            check(recent.remove().getRecordId()
                            .equals(restoredRecords.get(restoredRecords.size() - 5 + i).getRecordId()),
                    "recent queue insertion order restored at " + i);
        }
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
        changed.addUser(new User("F013", "new-password", User.Role.FARMER, "F013"));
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
        check(reloaded.findUser("F013").passwordMatches("new-password"),
                "changed user credential reloads");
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

    private static void verifyInvalidFiles(Path snapshot, Path malformed, Path version,
                                           Path invalidRelationship, Path invalidCredentials,
                                           Path duplicate, Path invalidCount, Path invalidNumber,
                                           Path invalidDate, Path missing) throws IOException {
        expectIOException("missing file", () -> LedgerFileStore.load(missing.toFile()));

        Files.writeString(malformed, "format.name=ILAM_TEA_LEDGER\nformat.version=\\uZZZZ\n");
        expectIOException("malformed Properties data", () -> LedgerFileStore.load(malformed.toFile()));

        Properties properties = readProperties(snapshot);
        properties.setProperty("format.version", "2");
        writeProperties(version, properties);
        expectIOException("unsupported version", () -> LedgerFileStore.load(version.toFile()));

        properties = readProperties(snapshot);
        properties.setProperty("collection.0.farmerId", "F999");
        writeProperties(invalidRelationship, properties);
        expectIOException("invalid collection relationship", () -> LedgerFileStore.load(invalidRelationship.toFile()));

        properties = readProperties(snapshot);
        properties.setProperty("user.0.salt", "not-base64!");
        writeProperties(invalidCredentials, properties);
        expectIOException("invalid Base64 credentials", () -> LedgerFileStore.load(invalidCredentials.toFile()));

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

    private static boolean equalNullable(String first, String second) {
        return first == null ? second == null : first.equals(second);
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

    private static void check(boolean condition, String name) {
        if (!condition) throw new IllegalStateException("Failed: " + name);
    }

    @FunctionalInterface
    private interface IoOperation {
        DataStore load() throws IOException;
    }
}
