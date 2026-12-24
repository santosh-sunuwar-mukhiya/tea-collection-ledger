package model;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Properties;

public final class LedgerFileStore {
    private static final String FORMAT_NAME = "ILAM_TEA_LEDGER";
    private static final String FORMAT_VERSION = "1";
    private static final int GRADE_COUNT = 4;

    private LedgerFileStore() { }

    public static void save(DataStore store, File destination) throws IOException {
        if (store == null) throw new IOException("Data store is required.");
        if (destination == null) throw new IOException("Destination file is required.");

        Properties properties = new Properties();
        properties.setProperty("format.name", FORMAT_NAME);
        properties.setProperty("format.version", FORMAT_VERSION);

        TeaGrade[] grades = store.getGrades();
        properties.setProperty("grades.count", Integer.toString(grades.length));
        for (int i = 0; i < grades.length; i++) {
            String prefix = "grade." + i + ".";
            TeaGrade grade = grades[i];
            properties.setProperty(prefix + "present", Boolean.toString(grade != null));
            if (grade != null) {
                properties.setProperty(prefix + "name", grade.getGradeName());
                properties.setProperty(prefix + "rate", Double.toString(grade.getRatePerKg()));
            }
        }

        List<Farmer> farmers = store.getFarmers();
        properties.setProperty("farmers.count", Integer.toString(farmers.size()));
        for (int i = 0; i < farmers.size(); i++) {
            Farmer farmer = farmers.get(i);
            String prefix = "farmer." + i + ".";
            properties.setProperty(prefix + "id", farmer.getFarmerId());
            properties.setProperty(prefix + "fullName", farmer.getFullName());
            properties.setProperty(prefix + "phone", farmer.getPhone());
            properties.setProperty(prefix + "villageWard", farmer.getVillageWard());
            properties.setProperty(prefix + "joinedDate", farmer.getJoinedDate());
        }

        List<CollectionRecord> records = store.getCollectionRecords();
        properties.setProperty("collections.count", Integer.toString(records.size()));
        for (int i = 0; i < records.size(); i++) {
            CollectionRecord record = records.get(i);
            String prefix = "collection." + i + ".";
            properties.setProperty(prefix + "id", record.getRecordId());
            properties.setProperty(prefix + "farmerId", record.getFarmerId());
            properties.setProperty(prefix + "gradeName", record.getGradeName());
            properties.setProperty(prefix + "weight", Double.toString(record.getWeightKg()));
            properties.setProperty(prefix + "rate", Double.toString(record.getRateAtTime()));
            properties.setProperty(prefix + "date", record.getDate());
            properties.setProperty(prefix + "paid", Boolean.toString(record.isPaid()));
        }

        List<Payment> payments = store.getPayments();
        properties.setProperty("payments.count", Integer.toString(payments.size()));
        for (int i = 0; i < payments.size(); i++) {
            Payment payment = payments.get(i);
            String prefix = "payment." + i + ".";
            properties.setProperty(prefix + "id", payment.getPaymentId());
            properties.setProperty(prefix + "farmerId", payment.getFarmerId());
            properties.setProperty(prefix + "amount", Double.toString(payment.getTotalAmount()));
            properties.setProperty(prefix + "date", payment.getDate());
            properties.setProperty(prefix + "method", payment.getMethod());
        }

        List<User> users = new ArrayList<>(store.getUsers().values());
        properties.setProperty("users.count", Integer.toString(users.size()));
        for (int i = 0; i < users.size(); i++) {
            User user = users.get(i);
            String prefix = "user." + i + ".";
            properties.setProperty(prefix + "username", user.getUsername());
            properties.setProperty(prefix + "salt",
                    Base64.getEncoder().encodeToString(user.copyPasswordSalt()));
            properties.setProperty(prefix + "hash",
                    Base64.getEncoder().encodeToString(user.copyPasswordHash()));
            properties.setProperty(prefix + "role", user.getRole().name());
            String linkedFarmerId = user.getLinkedFarmerId();
            properties.setProperty(prefix + "linkedFarmerId.present",
                    Boolean.toString(linkedFarmerId != null));
            if (linkedFarmerId != null) {
                properties.setProperty(prefix + "linkedFarmerId", linkedFarmerId);
            }
        }

        Path target = destination.toPath().toAbsolutePath();
        Path parent = target.getParent();
        if (parent == null) throw new IOException("Destination must have a parent directory.");
        Files.createDirectories(parent);
        Path temporary = Files.createTempFile(parent, "ledger-", ".tmp");
        try {
            try (OutputStream output = Files.newOutputStream(temporary)) {
                properties.store(output, "Ilam Tea Leaf Collection Ledger");
            }
            Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException exception) {
            IOException failure = new IOException(
                    "Atomic replacement is not supported for the destination file.", exception);
            deleteTemporaryFile(temporary, failure);
            throw failure;
        } catch (IOException exception) {
            IOException failure = new IOException("Unable to save ledger file: " + destination, exception);
            deleteTemporaryFile(temporary, failure);
            throw failure;
        }
    }

    public static DataStore load(File source) throws IOException {
        if (source == null) throw new IOException("Source file is required.");

        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(source.toPath())) {
            properties.load(input);
        } catch (IllegalArgumentException exception) {
            throw new IOException("Ledger file contains malformed Properties data: " + source, exception);
        } catch (IOException exception) {
            throw new IOException("Unable to read ledger file: " + source, exception);
        }

        if (!FORMAT_NAME.equals(required(properties, "format.name"))) {
            throw new IOException("Unsupported ledger file format.");
        }
        if (!FORMAT_VERSION.equals(required(properties, "format.version"))) {
            throw new IOException("Unsupported ledger format version: "
                    + properties.getProperty("format.version"));
        }

        DataStore restored = new DataStore();
        try {
            int gradeCount = readCount(properties, "grades.count");
            if (gradeCount != GRADE_COUNT) {
                throw new IOException("Ledger must contain exactly " + GRADE_COUNT + " grade slots.");
            }
            validateIndexedCount(properties, "grade", gradeCount);
            for (int i = 0; i < gradeCount; i++) {
                String prefix = "grade." + i + ".";
                if (readBoolean(properties, prefix + "present")) {
                    restored.setGrade(i, new TeaGrade(
                            required(properties, prefix + "name"),
                            readDouble(properties, prefix + "rate")));
                } else if (properties.containsKey(prefix + "name")
                        || properties.containsKey(prefix + "rate")) {
                    throw new IOException("Empty grade slot " + i + " contains grade data.");
                }
            }

            int farmerCount = readCount(properties, "farmers.count");
            validateIndexedCount(properties, "farmer", farmerCount);
            for (int i = 0; i < farmerCount; i++) {
                String prefix = "farmer." + i + ".";
                restored.addFarmer(new Farmer(
                        required(properties, prefix + "id"),
                        required(properties, prefix + "fullName"),
                        required(properties, prefix + "phone"),
                        required(properties, prefix + "villageWard"),
                        required(properties, prefix + "joinedDate")));
            }

            int collectionCount = readCount(properties, "collections.count");
            validateIndexedCount(properties, "collection", collectionCount);
            for (int i = 0; i < collectionCount; i++) {
                String prefix = "collection." + i + ".";
                restored.addCollectionRecord(new CollectionRecord(
                        required(properties, prefix + "id"),
                        required(properties, prefix + "farmerId"),
                        required(properties, prefix + "gradeName"),
                        readDouble(properties, prefix + "weight"),
                        readDouble(properties, prefix + "rate"),
                        required(properties, prefix + "date"),
                        readBoolean(properties, prefix + "paid")));
            }

            int paymentCount = readCount(properties, "payments.count");
            validateIndexedCount(properties, "payment", paymentCount);
            for (int i = 0; i < paymentCount; i++) {
                String prefix = "payment." + i + ".";
                restored.addPayment(new Payment(
                        required(properties, prefix + "id"),
                        required(properties, prefix + "farmerId"),
                        readDouble(properties, prefix + "amount"),
                        required(properties, prefix + "date"),
                        required(properties, prefix + "method")));
            }

            int userCount = readCount(properties, "users.count");
            validateIndexedCount(properties, "user", userCount);
            for (int i = 0; i < userCount; i++) {
                String prefix = "user." + i + ".";
                String linkedFarmerId = readBoolean(properties, prefix + "linkedFarmerId.present")
                        ? required(properties, prefix + "linkedFarmerId") : null;
                User.Role role;
                try {
                    role = User.Role.valueOf(required(properties, prefix + "role"));
                } catch (IllegalArgumentException exception) {
                    throw invalidValue(prefix + "role", properties.getProperty(prefix + "role"), exception);
                }
                restored.addUser(User.restore(
                        required(properties, prefix + "username"),
                        decodeBase64(properties, prefix + "salt"),
                        decodeBase64(properties, prefix + "hash"),
                        role,
                        linkedFarmerId));
            }
        } catch (IllegalArgumentException exception) {
            throw new IOException("Ledger data violates model validation rules: "
                    + exception.getMessage(), exception);
        }
        return restored;
    }

    private static int readCount(Properties properties, String key) throws IOException {
        String value = required(properties, key);
        try {
            int count = Integer.parseInt(value);
            if (count < 0 || count > properties.size()) {
                throw new NumberFormatException("count is outside the valid range");
            }
            return count;
        } catch (NumberFormatException exception) {
            throw invalidValue(key, value, exception);
        }
    }

    private static double readDouble(Properties properties, String key) throws IOException {
        String value = required(properties, key);
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException exception) {
            throw invalidValue(key, value, exception);
        }
    }

    private static boolean readBoolean(Properties properties, String key) throws IOException {
        String value = required(properties, key);
        if ("true".equals(value)) return true;
        if ("false".equals(value)) return false;
        throw invalidValue(key, value, new IllegalArgumentException("Expected true or false."));
    }

    private static byte[] decodeBase64(Properties properties, String key) throws IOException {
        String value = required(properties, key);
        try {
            return Base64.getDecoder().decode(value);
        } catch (IllegalArgumentException exception) {
            throw invalidValue(key, value, exception);
        }
    }

    private static void validateIndexedCount(Properties properties, String prefix, int count) throws IOException {
        String indexedPrefix = prefix + ".";
        for (String key : properties.stringPropertyNames()) {
            if (!key.startsWith(indexedPrefix)) continue;
            int fieldSeparator = key.indexOf('.', indexedPrefix.length());
            if (fieldSeparator < 0) {
                throw new IOException("Malformed indexed ledger property: " + key);
            }
            String indexValue = key.substring(indexedPrefix.length(), fieldSeparator);
            try {
                int index = Integer.parseInt(indexValue);
                if (index < 0 || index >= count) {
                    throw new IOException("Ledger record count does not include indexed property: " + key);
                }
            } catch (NumberFormatException exception) {
                throw invalidValue(key, indexValue, exception);
            }
        }
    }

    private static void deleteTemporaryFile(Path temporary, IOException failure) {
        try {
            Files.deleteIfExists(temporary);
        } catch (IOException cleanupException) {
            failure.addSuppressed(cleanupException);
        }
    }

    private static String required(Properties properties, String key) throws IOException {
        String value = properties.getProperty(key);
        if (value == null) throw new IOException("Missing required ledger property: " + key);
        return value;
    }

    private static IOException invalidValue(String key, String value, Exception cause) {
        return new IOException("Invalid value for ledger property " + key + ": " + value, cause);
    }
}
