package controller;

import algorithms.Algorithms;
import data.DataStore;
import model.CollectionRecord;
import model.Farmer;
import model.Payment;
import model.TeaGrade;
import model.User;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedList;

public class LedgerController {
    private final DataStore store;

    public LedgerController(DataStore store) { this.store = store; }

    public User authenticate(String username, String password, User.Role role) {
        if (username == null) return null;
        User user = store.findUser(username.trim());
        if (user == null || !user.getPassword().equals(password) || user.getRole() != role) return null;
        return user;
    }

    public ArrayList<Farmer> getFarmers() { return store.getFarmers(); }
    public LinkedList<CollectionRecord> getCollectionRecords() { return store.getCollectionRecords(); }
    public ArrayList<Payment> getPayments() { return store.getPayments(); }
    public TeaGrade[] getGrades() { return store.getGrades(); }
    public Farmer getFarmer(String farmerId) { return store.findFarmer(farmerId); }

    public void addFarmer(String farmerId, String name, String phone, String village, String joinedDate) {
        validateFarmer(farmerId, name, phone, village, joinedDate);
        String normalizedId = farmerId.trim().toUpperCase();
        if (store.hasFarmerId(normalizedId) || store.findUser(normalizedId) != null) {
            throw new IllegalArgumentException("Farmer ID already exists or is reserved.");
        }
        Farmer farmer = new Farmer(normalizedId, name.trim(), phone.trim(), village.trim(), joinedDate.trim());
        store.addFarmer(farmer);
        store.addUser(new User(farmer.getFarmerId(), "1234", User.Role.FARMER, farmer.getFarmerId()));
    }

    public void updateFarmer(String originalId, String farmerId, String name, String phone,
                             String village, String joinedDate) {
        validateFarmer(farmerId, name, phone, village, joinedDate);
        String normalizedId = farmerId.trim().toUpperCase();
        if (!originalId.equalsIgnoreCase(normalizedId)
                && (store.hasFarmerId(normalizedId) || store.findUser(normalizedId) != null)) {
            throw new IllegalArgumentException("Farmer ID already exists or is reserved.");
        }
        Farmer updated = new Farmer(normalizedId, name.trim(), phone.trim(), village.trim(), joinedDate.trim());
        if (!store.updateFarmer(originalId, updated)) throw new IllegalArgumentException("Farmer was not found.");
        if (!originalId.equalsIgnoreCase(updated.getFarmerId())) {
            User oldUser = store.findUser(originalId);
            store.removeUser(originalId);
            if (oldUser != null) {
                oldUser.setUsername(updated.getFarmerId());
                oldUser.setLinkedFarmerId(updated.getFarmerId());
                store.addUser(oldUser);
            }
            for (CollectionRecord record : store.getCollectionRecords()) {
                if (record.getFarmerId().equalsIgnoreCase(originalId)) record.setFarmerId(updated.getFarmerId());
            }
        }
    }

    public void deleteFarmer(String farmerId) {
        if (!store.removeFarmer(farmerId)) throw new IllegalArgumentException("Farmer was not found.");
        store.removeCollectionRecordsForFarmer(farmerId);
    }

    public void updateGradeRate(String gradeName, double rate) {
        if (!Double.isFinite(rate) || rate <= 0) throw new IllegalArgumentException("Rate must be a positive number.");
        for (TeaGrade grade : store.getGrades()) {
            if (grade.getGradeName().equals(gradeName)) {
                grade.setRatePerKg(rate);
                return;
            }
        }
        throw new IllegalArgumentException("Tea grade was not found.");
    }

    public double getRate(String gradeName) {
        for (TeaGrade grade : store.getGrades()) {
            if (grade.getGradeName().equals(gradeName)) return grade.getRatePerKg();
        }
        throw new IllegalArgumentException("Tea grade was not found.");
    }

    public double calculateAmount(String gradeName, double weight) {
        return getRate(gradeName) * weight;
    }

    public CollectionRecord addCollection(String farmerId, String gradeName, double weight, String date) {
        if (store.findFarmer(farmerId) == null) throw new IllegalArgumentException("Select a valid farmer.");
        if (!Double.isFinite(weight) || weight <= 0) throw new IllegalArgumentException("Weight must be a positive number.");
        validateDate(date);
        double rate = getRate(gradeName);
        CollectionRecord record = new CollectionRecord(
                String.format("C%03d", store.nextRecordNumber()), farmerId, gradeName, weight, rate, date, false);
        store.addCollectionRecord(record);
        return record;
    }

    public void deleteCollection(String recordId) {
        if (!store.removeCollectionRecord(recordId)) throw new IllegalArgumentException("Collection record was not found.");
    }

    public Payment payFarmer(String farmerId, String method) {
        if (store.findFarmer(farmerId) == null) throw new IllegalArgumentException("Farmer was not found.");
        if (!"Cash".equals(method) && !"Bank Transfer".equals(method) && !"eSewa".equals(method)) {
            throw new IllegalArgumentException("Choose a valid payment method.");
        }
        double total = 0;
        for (CollectionRecord record : store.getCollectionRecords()) {
            if (record.getFarmerId().equalsIgnoreCase(farmerId) && !record.isPaid()) total += record.getAmount();
        }
        if (total <= 0) throw new IllegalArgumentException("This farmer has no unpaid balance.");
        for (CollectionRecord record : store.getCollectionRecords()) {
            if (record.getFarmerId().equalsIgnoreCase(farmerId) && !record.isPaid()) record.setPaid(true);
        }
        Payment payment = new Payment(String.format("P%03d", store.nextPaymentNumber()),
                farmerId, total, LocalDate.now().toString(), method);
        store.addPayment(payment);
        return payment;
    }

    public TimedResult<ArrayList<Farmer>> searchFarmersByName(String query) {
        long start = System.nanoTime();
        ArrayList<Farmer> result = Algorithms.linearSearchFarmersByName(store.getFarmers(), query);
        return timed(result, start);
    }

    public TimedResult<Farmer> searchFarmerById(String farmerId) {
        long start = System.nanoTime();
        Farmer result = Algorithms.binarySearchFarmerById(store.getFarmers(), farmerId);
        return timed(result, start);
    }

    public TimedResult<ArrayList<Farmer>> sortFarmersByName(boolean ascending) {
        long start = System.nanoTime();
        return timed(Algorithms.bubbleSortFarmersByName(store.getFarmers(), ascending), start);
    }

    public TimedResult<ArrayList<Farmer>> sortFarmersByQuantity(boolean ascending) {
        long start = System.nanoTime();
        HashMap<String, Double> totals = new HashMap<>();
        for (CollectionRecord record : store.getCollectionRecords()) {
            double current = totals.containsKey(record.getFarmerId()) ? totals.get(record.getFarmerId()) : 0.0;
            totals.put(record.getFarmerId(), current + record.getWeightKg());
        }
        return timed(Algorithms.bubbleSortFarmersByQuantity(store.getFarmers(), totals, ascending), start);
    }

    public TimedResult<ArrayList<CollectionRecord>> searchCollectionsByDate(String date) {
        long start = System.nanoTime();
        return timed(Algorithms.linearSearchRecordsByDate(store.getCollectionRecords(), date), start);
    }

    public TimedResult<ArrayList<CollectionRecord>> sortCollections(String field, boolean ascending) {
        long start = System.nanoTime();
        return timed(Algorithms.mergeSortRecords(store.getCollectionRecords(), field, ascending), start);
    }

    public ArrayList<CollectionRecord> getRecordsForFarmer(String farmerId) {
        ArrayList<CollectionRecord> result = new ArrayList<>();
        for (CollectionRecord record : store.getCollectionRecords()) {
            if (record.getFarmerId().equalsIgnoreCase(farmerId)) result.add(record);
        }
        return result;
    }

    public double[] getFarmerTotals(String farmerId) {
        double[] totals = new double[3];
        for (CollectionRecord record : store.getCollectionRecords()) {
            if (record.getFarmerId().equalsIgnoreCase(farmerId)) {
                totals[0] += record.getAmount();
                if (record.isPaid()) totals[1] += record.getAmount();
                else totals[2] += record.getAmount();
            }
        }
        return totals;
    }

    public HashMap<String, Double> getPendingBalances() {
        HashMap<String, Double> pending = new HashMap<>();
        for (CollectionRecord record : store.getCollectionRecords()) {
            if (!record.isPaid()) {
                double current = pending.containsKey(record.getFarmerId()) ? pending.get(record.getFarmerId()) : 0.0;
                pending.put(record.getFarmerId(), current + record.getAmount());
            }
        }
        return pending;
    }

    public double getPendingTotal() {
        double total = 0;
        for (Double balance : getPendingBalances().values()) total += balance;
        return total;
    }

    public double[] getTodayTotals() {
        double[] totals = new double[2];
        String today = LocalDate.now().toString();
        for (CollectionRecord record : store.getCollectionRecords()) {
            if (record.getDate().equals(today)) {
                totals[0] += record.getWeightKg();
                totals[1] += record.getAmount();
            }
        }
        return totals;
    }

    public ArrayList<CollectionRecord> getLatestRecords(int count) {
        LinkedList<CollectionRecord> records = store.getCollectionRecords();
        ArrayList<CollectionRecord> latest = new ArrayList<>();
        for (int i = records.size() - 1; i >= 0 && latest.size() < count; i--) latest.add(records.get(i));
        return latest;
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
            LocalDate.parse(date);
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
