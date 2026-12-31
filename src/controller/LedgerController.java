package controller;

import model.CollectionRecord;
import model.DataStore;
import model.Farmer;
import model.LedgerFileStore;
import model.Payment;
import model.TeaGrade;
import model.User;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Queue;
import java.util.function.Function;

public class LedgerController {
    private static final String DEMO_ADMIN_USERNAME = "admin";
    private static final String DEMO_ADMIN_PASSWORD = "admin123";

    private DataStore store;
    private final File persistenceFile;
    private User authenticatedUser;

    public LedgerController(DataStore store) {
        this.store = store;
        this.persistenceFile = null;
    }

    public LedgerController(DataStore store, File persistenceFile) {
        if (store == null) throw new IllegalArgumentException("Data store is required.");
        if (persistenceFile == null) throw new IllegalArgumentException("Persistence file is required.");
        this.store = store;
        this.persistenceFile = persistenceFile;
    }

    /**
     * Classroom demo administrator login. The credentials are intentionally
     * hard-coded and are not stored in the ledger file.
     */
    public User authenticateAdmin(String username, String password) {
        authenticatedUser = null;
        if (username == null || username.trim().isEmpty()
                || password == null || password.isEmpty()) {
            return null;
        }
        if (!DEMO_ADMIN_USERNAME.equals(username.trim())
                || !DEMO_ADMIN_PASSWORD.equals(password)) {
            return null;
        }
        User admin = new User(DEMO_ADMIN_USERNAME, User.Role.ADMIN, null);
        authenticatedUser = admin;
        return admin;
    }

    /**
     * Farmer sign-in uses the existing farmer record only. The lookup is
     * case-insensitive, but the session stores the canonical ID from the record.
     */
    public User authenticateFarmer(String farmerId) {
        authenticatedUser = null;
        if (farmerId == null || farmerId.trim().isEmpty()) return null;
        Farmer farmer = store.findFarmer(farmerId.trim());
        if (farmer == null) return null;
        String canonicalFarmerId = farmer.getFarmerId();
        User farmerUser = new User(canonicalFarmerId, User.Role.FARMER, canonicalFarmerId);
        authenticatedUser = farmerUser;
        return farmerUser;
    }

    /**
     * Session checks compare the exact active session object, not a freshly
     * created User with the same fields.
     */
    public boolean isAuthenticated(User user) {
        return user != null && authenticatedUser == user;
    }

    public void logout() { authenticatedUser = null; }

    public ArrayList<Farmer> getFarmers() {
        requireAdmin();
        return copyFarmers(store.getFarmers());
    }

    public List<CollectionRecord> getCollectionRecords() {
        requireAdmin();
        ArrayList<CollectionRecord> records = new ArrayList<>();
        for (CollectionRecord record : store.getCollectionRecords()) records.add(copyRecord(record));
        return records;
    }

    public ArrayList<Payment> getPayments() {
        requireAdmin();
        ArrayList<Payment> payments = new ArrayList<>();
        for (Payment payment : store.getPayments()) payments.add(copyPayment(payment));
        return payments;
    }

    public TeaGrade[] getGrades() {
        TeaGrade[] grades = store.getGrades();
        TeaGrade[] copies = new TeaGrade[grades.length];
        for (int i = 0; i < grades.length; i++) {
            if (grades[i] != null) copies[i] = copyGrade(grades[i]);
        }
        return copies;
    }

    public Farmer getFarmer(String farmerId) {
        requireFarmerScope(farmerId);
        Farmer farmer = store.findFarmer(farmerId);
        return farmer == null ? null : copyFarmer(farmer);
    }

    public void addFarmer(String farmerId, String name, String phone, String village, String joinedDate) {
        requireAdmin();
        validateFarmer(farmerId, name, phone, village, joinedDate);
        String normalizedId = farmerId.trim().toUpperCase();
        Farmer farmer = new Farmer(normalizedId, name.trim(), phone.trim(), village.trim(), joinedDate.trim());
        mutateStore(candidate -> {
            if (candidate.hasFarmerId(normalizedId)) {
                throw new IllegalArgumentException("Farmer ID already exists or is reserved.");
            }
            candidate.addFarmer(farmer);
            return null;
        });
    }

    public void updateFarmer(String originalId, String farmerId, String name, String phone,
                             String village, String joinedDate) {
        requireAdmin();
        requireText(originalId, "Original farmer ID");
        validateFarmer(farmerId, name, phone, village, joinedDate);
        Farmer existing = store.findFarmer(originalId);
        if (existing == null) throw new IllegalArgumentException("Farmer was not found.");

        String originalFarmerId = existing.getFarmerId();
        String normalizedId = farmerId.trim().toUpperCase();
        boolean renamed = !originalFarmerId.equalsIgnoreCase(normalizedId);
        Farmer updated = new Farmer(normalizedId, name.trim(), phone.trim(), village.trim(), joinedDate.trim());
        mutateStore(candidate -> {
            if (renamed && candidate.hasFarmerId(normalizedId)) {
                throw new IllegalArgumentException("Farmer ID already exists or is reserved.");
            }
            if (!candidate.updateFarmer(originalFarmerId, updated)) {
                if (candidate.findFarmer(originalFarmerId) == null) {
                    throw new IllegalArgumentException("Farmer was not found.");
                }
                throw new IllegalArgumentException("Farmer ID already exists or is reserved.");
            }
            return null;
        });
    }

    public void deleteFarmer(String farmerId) {
        requireAdmin();
        Farmer farmer = store.findFarmer(farmerId);
        if (farmer == null) throw new IllegalArgumentException("Farmer was not found.");
        mutateStore(candidate -> {
            Farmer candidateFarmer = candidate.findFarmer(farmer.getFarmerId());
            if (candidateFarmer == null) throw new IllegalArgumentException("Farmer was not found.");
            if (candidate.hasCollectionRecordsForFarmer(candidateFarmer.getFarmerId())) {
            throw new IllegalArgumentException("Farmer cannot be deleted because collection records exist.");
            }
            if (candidate.hasPaymentsForFarmer(candidateFarmer.getFarmerId())) {
            throw new IllegalArgumentException("Farmer cannot be deleted because payment records exist.");
            }
            if (!candidate.removeFarmer(candidateFarmer.getFarmerId())) {
                throw new IllegalArgumentException("Farmer was not found.");
            }
            return null;
        });
    }

    public void updateGradeRate(String gradeName, double rate) {
        requireAdmin();
        if (!Double.isFinite(rate) || rate <= 0) throw new IllegalArgumentException("Rate must be a positive number.");
        mutateStore(candidate -> {
            if (!candidate.updateGradeRate(gradeName, rate)) {
                throw new IllegalArgumentException("Tea grade was not found.");
            }
            return null;
        });
    }

    public double getRate(String gradeName) {
        for (TeaGrade grade : store.getGrades()) {
            if (grade.getGradeName().equalsIgnoreCase(gradeName)) return grade.getRatePerKg();
        }
        throw new IllegalArgumentException("Tea grade was not found.");
    }

    public double calculateAmount(String gradeName, double weight) {
        return CollectionRecord.calculateAmount(weight, getRate(gradeName));
    }

    public CollectionRecord addCollection(String farmerId, String gradeName, double weight, String date) {
        requireAdmin();
        if (!Double.isFinite(weight) || weight <= 0) throw new IllegalArgumentException("Weight must be a positive number.");
        validateDate(date);
        return mutateStore(candidate -> {
            if (candidate.findFarmer(farmerId) == null) {
                throw new IllegalArgumentException("Select a valid farmer.");
            }
            double rate = getRate(candidate, gradeName);
            CollectionRecord record = new CollectionRecord(
                    String.format("C%03d", candidate.nextRecordNumber()),
                    farmerId, gradeName, weight, rate, date.trim(), false);
            candidate.addCollectionRecord(record);
            return copyRecord(record);
        });
    }

    public CollectionRecord updateCollection(String recordId, String farmerId, String gradeName,
                                             double weight, String date) {
        requireAdmin();
        requireText(recordId, "Collection record");
        if (!Double.isFinite(weight) || weight <= 0) throw new IllegalArgumentException("Weight must be a positive number.");
        validateDate(date);
        return mutateStore(candidate -> {
            if (candidate.findFarmer(farmerId) == null) {
                throw new IllegalArgumentException("Select a valid farmer.");
            }
            double rate = getRate(candidate, gradeName);
            for (CollectionRecord record : candidate.getCollectionRecords()) {
                if (record.getRecordId().equals(recordId)) {
                    if (record.isPaid()) {
                        throw new IllegalArgumentException("Paid collection records cannot be changed.");
                    }
                    CollectionRecord updated = new CollectionRecord(recordId, farmerId, gradeName,
                            weight, rate, date.trim(), false);
                    CollectionRecord storedUpdate = candidate.updateUnpaidCollectionRecord(updated);
                    if (storedUpdate == null) {
                        throw new IllegalArgumentException("Paid collection records cannot be changed.");
                    }
                    return copyRecord(storedUpdate);
                }
            }
            throw new IllegalArgumentException("Collection record was not found.");
        });
    }

    public void deleteCollection(String recordId) {
        requireAdmin();
        try {
            mutateStore(candidate -> {
                if (!candidate.removeCollectionRecord(recordId)) {
                    throw new IllegalArgumentException("Collection record was not found.");
                }
                return null;
            });
        } catch (IllegalStateException exception) {
            throw new IllegalArgumentException(exception.getMessage(), exception);
        }
    }

    public Payment payFarmer(String farmerId, String method) {
        requireAdmin();
        if (!"Cash".equals(method) && !"Bank Transfer".equals(method) && !"eSewa".equals(method)) {
            throw new IllegalArgumentException("Choose a valid payment method.");
        }
        return mutateStore(candidate -> {
            if (candidate.findFarmer(farmerId) == null) {
                throw new IllegalArgumentException("Farmer was not found.");
            }
            Payment payment = candidate.recordPaymentForFarmer(
                    farmerId, String.format("P%03d", candidate.nextPaymentNumber()),
                    LocalDate.now().toString(), method);
            return copyPayment(payment);
        });
    }

    public TimedResult<ArrayList<Farmer>> searchFarmersByName(String query) {
        requireAdmin();
        long start = System.nanoTime();
        ArrayList<Farmer> result = copyFarmers(Algorithms.linearSearchFarmersByName(store.getFarmers(), query));
        return timed(result, start);
    }

    public TimedResult<Farmer> searchFarmerById(String farmerId) {
        requireAdmin();
        long start = System.nanoTime();
        Farmer result = Algorithms.binarySearchFarmerById(store.getFarmers(), farmerId);
        return timed(result == null ? null : copyFarmer(result), start);
    }

    public TimedResult<ArrayList<Farmer>> sortFarmersByName(boolean ascending) {
        requireAdmin();
        long start = System.nanoTime();
        return timed(copyFarmers(Algorithms.bubbleSortFarmersByName(store.getFarmers(), ascending)), start);
    }

    public TimedResult<ArrayList<Farmer>> sortFarmersByQuantity(boolean ascending) {
        requireAdmin();
        long start = System.nanoTime();
        HashMap<String, Double> totals = new HashMap<>();
        for (CollectionRecord record : store.getCollectionRecords()) {
            double current = totals.containsKey(record.getFarmerId()) ? totals.get(record.getFarmerId()) : 0.0;
            totals.put(record.getFarmerId(), addFinite(current, record.getWeightKg(), "Farmer weight total"));
        }
        return timed(copyFarmers(Algorithms.bubbleSortFarmersByQuantity(store.getFarmers(), totals, ascending)), start);
    }

    public TimedResult<ArrayList<CollectionRecord>> searchCollectionsByDate(String date) {
        requireAdmin();
        validateDate(date);
        long start = System.nanoTime();
        return timed(copyRecords(Algorithms.linearSearchRecordsByDate(store.getCollectionRecords(), date)), start);
    }

    public TimedResult<ArrayList<CollectionRecord>> sortCollections(String field, boolean ascending) {
        requireAdmin();
        long start = System.nanoTime();
        return timed(copyRecords(Algorithms.mergeSortRecords(store.getCollectionRecords(), field, ascending)), start);
    }

    public ArrayList<CollectionRecord> getRecordsForFarmer(String farmerId) {
        requireFarmerScope(farmerId);
        ArrayList<CollectionRecord> result = new ArrayList<>();
        for (CollectionRecord record : store.getCollectionRecords()) {
            if (record.getFarmerId().equalsIgnoreCase(farmerId)) result.add(copyRecord(record));
        }
        return result;
    }

    public double[] getFarmerTotals(String farmerId) {
        requireFarmerScope(farmerId);
        double[] totals = new double[3];
        for (CollectionRecord record : store.getCollectionRecords()) {
            if (record.getFarmerId().equalsIgnoreCase(farmerId)) {
                double amount = record.getAmount();
                totals[0] = addFinite(totals[0], amount, "Farmer collection total");
                if (record.isPaid()) totals[1] = addFinite(totals[1], amount, "Farmer paid total");
                else totals[2] = addFinite(totals[2], amount, "Farmer unpaid total");
            }
        }
        return totals;
    }

    public HashMap<String, Double> getPendingBalances() {
        requireAdmin();
        HashMap<String, Double> pending = new HashMap<>();
        for (CollectionRecord record : store.getCollectionRecords()) {
            if (!record.isPaid()) {
                double current = pending.containsKey(record.getFarmerId()) ? pending.get(record.getFarmerId()) : 0.0;
                pending.put(record.getFarmerId(),
                        addFinite(current, record.getAmount(), "Farmer pending balance"));
            }
        }
        return pending;
    }

    public double getPendingTotal() {
        requireAdmin();
        double total = 0;
        for (Double balance : getPendingBalances().values()) {
            total = addFinite(total, balance, "Overall pending total");
        }
        return total;
    }

    public double[] getTodayTotals() {
        requireAdmin();
        double[] totals = new double[2];
        String today = LocalDate.now().toString();
        for (CollectionRecord record : store.getCollectionRecords()) {
            if (record.getDate().equals(today)) {
                totals[0] = addFinite(totals[0], record.getWeightKg(), "Today's collection weight");
                totals[1] = addFinite(totals[1], record.getAmount(), "Today's collection amount");
            }
        }
        return totals;
    }

    public ArrayList<CollectionRecord> getLatestRecords(int count) {
        requireAdmin();
        int requestedCount = Math.max(0, Math.min(count, 5));
        Queue<CollectionRecord> recentRecords = store.getRecentCollectionRecords();
        ArrayList<CollectionRecord> records = new ArrayList<>(recentRecords);
        ArrayList<CollectionRecord> latest = new ArrayList<>();
        for (int i = records.size() - 1; i >= 0 && latest.size() < requestedCount; i--) {
            latest.add(copyRecord(records.get(i)));
        }
        return latest;
    }

    private void requireAdmin() {
        User user = requireAuthenticated();
        if (user.getRole() != User.Role.ADMIN) {
            throw new SecurityException("Administrator access is required.");
        }
    }

    private static double addFinite(double total, double amount, String label) {
        double result = total + amount;
        if (!Double.isFinite(amount) || !Double.isFinite(result)) {
            throw new ArithmeticException(label + " exceeds the finite numeric range.");
        }
        return result;
    }

    private void requireFarmerScope(String farmerId) {
        User user = requireAuthenticated();
        if (user.getRole() == User.Role.ADMIN) return;
        if (user.getRole() != User.Role.FARMER) {
            throw new SecurityException("Farmer access is required.");
        }
        String linkedFarmerId = user.getLinkedFarmerId();
        if (linkedFarmerId == null || farmerId == null || !linkedFarmerId.equalsIgnoreCase(farmerId)) {
            throw new SecurityException("Farmers can access only their own records.");
        }
    }

    private User requireAuthenticated() {
        if (authenticatedUser == null) {
            throw new SecurityException("Sign in is required.");
        }
        return authenticatedUser;
    }

    private ArrayList<Farmer> copyFarmers(ArrayList<Farmer> farmers) {
        ArrayList<Farmer> copies = new ArrayList<>(farmers.size());
        for (Farmer farmer : farmers) copies.add(copyFarmer(farmer));
        return copies;
    }

    private ArrayList<CollectionRecord> copyRecords(ArrayList<CollectionRecord> records) {
        ArrayList<CollectionRecord> copies = new ArrayList<>(records.size());
        for (CollectionRecord record : records) copies.add(copyRecord(record));
        return copies;
    }

    private Farmer copyFarmer(Farmer farmer) {
        return new Farmer(farmer.getFarmerId(), farmer.getFullName(), farmer.getPhone(),
                farmer.getVillageWard(), farmer.getJoinedDate());
    }

    private CollectionRecord copyRecord(CollectionRecord record) {
        return new CollectionRecord(record.getRecordId(), record.getFarmerId(), record.getGradeName(),
                record.getWeightKg(), record.getRateAtTime(), record.getDate(), record.isPaid());
    }

    private double getRate(DataStore candidate, String gradeName) {
        for (TeaGrade grade : candidate.getGrades()) {
            if (grade.getGradeName().equalsIgnoreCase(gradeName)) return grade.getRatePerKg();
        }
        throw new IllegalArgumentException("Tea grade was not found.");
    }

    private <T> T mutateStore(Function<DataStore, T> operation) {
        if (persistenceFile == null) return operation.apply(store);

        DataStore candidate = store.copy();
        T result = operation.apply(candidate);
        try {
            LedgerFileStore.save(candidate, persistenceFile);
        } catch (IOException exception) {
            throw new UncheckedIOException(
                    "The change could not be saved and was not applied to the active application state.",
                    exception);
        }
        store = candidate;
        return result;
    }

    private Payment copyPayment(Payment payment) {
        return new Payment(payment.getPaymentId(), payment.getFarmerId(), payment.getTotalAmount(),
                payment.getDate(), payment.getMethod());
    }

    private TeaGrade copyGrade(TeaGrade grade) {
        return new TeaGrade(grade.getGradeName(), grade.getRatePerKg());
    }

    private void validateFarmer(String farmerId, String name, String phone, String village, String joinedDate) {
        requireText(farmerId, "Farmer ID");
        requireText(name, "Full name");
        requireText(phone, "Phone");
        requireText(village, "Village / ward");
        requireText(joinedDate, "Joined date");
        if (!phone.trim().matches("\\d{10}")) throw new IllegalArgumentException("Phone must contain exactly 10 digits.");
        validateDate(joinedDate);
    }

    private void validateDate(String date) {
        requireText(date, "Date");
        try {
            LocalDate.parse(date.trim());
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException("Date must be a valid date in yyyy-MM-dd format.");
        }
    }

    private void requireText(String value, String label) {
        if (value == null || value.trim().isEmpty()) throw new IllegalArgumentException(label + " is required.");
    }

    private <T> TimedResult<T> timed(T result, long start) {
        return new TimedResult<>(result, (System.nanoTime() - start) / 1_000_000.0);
    }
}
