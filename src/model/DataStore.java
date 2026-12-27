package model;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;
import java.util.Set;

public class DataStore {
    private final TeaGrade[] grades = new TeaGrade[4];
    private final ArrayList<Farmer> farmers = new ArrayList<>();
    private final List<CollectionRecord> collectionRecords = new ArrayList<>();
    private final Queue<CollectionRecord> recentCollectionRecords = new LinkedList<>();
    private final ArrayList<Payment> payments = new ArrayList<>();
    private final HashMap<String, User> users = new HashMap<>();

    public TeaGrade[] getGrades() {
        TeaGrade[] copies = new TeaGrade[grades.length];
        for (int i = 0; i < grades.length; i++) {
            if (grades[i] != null) copies[i] = copyGrade(grades[i]);
        }
        return copies;
    }
    public ArrayList<Farmer> getFarmers() {
        ArrayList<Farmer> copies = new ArrayList<>(farmers.size());
        for (Farmer farmer : farmers) copies.add(copyFarmer(farmer));
        return copies;
    }
    public List<CollectionRecord> getCollectionRecords() {
        ArrayList<CollectionRecord> copies = new ArrayList<>(collectionRecords.size());
        for (CollectionRecord record : collectionRecords) copies.add(copyRecord(record));
        return copies;
    }
    public Queue<CollectionRecord> getRecentCollectionRecords() {
        Queue<CollectionRecord> copies = new LinkedList<>();
        for (CollectionRecord record : recentCollectionRecords) copies.add(copyRecord(record));
        return copies;
    }
    public ArrayList<Payment> getPayments() {
        ArrayList<Payment> copies = new ArrayList<>(payments.size());
        for (Payment payment : payments) copies.add(copyPayment(payment));
        return copies;
    }
    public HashMap<String, User> getUsers() { return new HashMap<>(users); }

    public DataStore copy() {
        DataStore copy = new DataStore();
        for (int i = 0; i < grades.length; i++) {
            if (grades[i] != null) copy.grades[i] = copyGrade(grades[i]);
        }
        for (Farmer farmer : farmers) copy.farmers.add(copyFarmer(farmer));
        for (CollectionRecord record : collectionRecords) {
            CollectionRecord copiedRecord = copyRecord(record);
            copy.collectionRecords.add(copiedRecord);
        }
        int firstRecentIndex = Math.max(0, copy.collectionRecords.size() - 5);
        for (int i = firstRecentIndex; i < copy.collectionRecords.size(); i++) {
            copy.recentCollectionRecords.add(copy.collectionRecords.get(i));
        }
        for (Payment payment : payments) copy.payments.add(copyPayment(payment));
        copy.users.putAll(users);
        return copy;
    }

    public void setGrade(int index, TeaGrade grade) {
        if (index < 0 || index >= grades.length) {
            throw new IllegalArgumentException("Grade index must be between 0 and 3.");
        }
        TeaGrade storedGrade = grade == null ? null : copyGrade(grade);
        TeaGrade previousGrade = grades[index];
        if (storedGrade != null) {
            for (int i = 0; i < grades.length; i++) {
                if (i != index && grades[i] != null
                        && grades[i].getGradeName().equalsIgnoreCase(storedGrade.getGradeName())) {
                    throw new IllegalArgumentException("Tea grade name already exists.");
                }
            }
        }
        if (previousGrade != null
                && (storedGrade == null
                || !previousGrade.getGradeName().equalsIgnoreCase(storedGrade.getGradeName()))
                && hasCollectionRecordsForGrade(previousGrade.getGradeName())) {
            throw new IllegalArgumentException("Tea grade cannot be replaced while collection records reference it.");
        }
        grades[index] = storedGrade;
    }

    private boolean hasCollectionRecordsForGrade(String gradeName) {
        for (CollectionRecord record : collectionRecords) {
            if (record.getGradeName().equalsIgnoreCase(gradeName)) return true;
        }
        return false;
    }

    public boolean updateGradeRate(String gradeName, double rate) {
        if (!Double.isFinite(rate) || rate <= 0) {
            throw new IllegalArgumentException("Rate must be a positive number.");
        }
        for (TeaGrade grade : grades) {
            if (grade != null && grade.getGradeName().equalsIgnoreCase(gradeName)) {
                grade.setRatePerKg(rate);
                return true;
            }
        }
        return false;
    }
    public void addFarmer(Farmer farmer) {
        Farmer storedFarmer = copyFarmer(farmer);
        if (hasFarmerId(storedFarmer.getFarmerId())) {
            throw new IllegalArgumentException("Farmer ID already exists.");
        }
        if (findUser(storedFarmer.getFarmerId()) != null) {
            throw new IllegalArgumentException("Farmer ID is already reserved by a username.");
        }
        insertFarmer(storedFarmer);
    }

    private void insertFarmer(Farmer storedFarmer) {
        int index = 0;
        while (index < farmers.size()
                && farmers.get(index).getFarmerId().compareToIgnoreCase(storedFarmer.getFarmerId()) < 0) {
            index++;
        }
        farmers.add(index, storedFarmer);
    }
    public boolean hasFarmerId(String farmerId) {
        for (Farmer farmer : farmers) {
            if (farmer.getFarmerId().equalsIgnoreCase(farmerId)) return true;
        }
        return false;
    }
    public Farmer findFarmer(String farmerId) {
        Farmer farmer = findFarmerInternal(farmerId);
        return farmer == null ? null : copyFarmer(farmer);
    }
    public boolean hasCollectionRecordsForFarmer(String farmerId) {
        for (CollectionRecord record : collectionRecords) {
            if (record.getFarmerId().equalsIgnoreCase(farmerId)) return true;
        }
        return false;
    }
    public boolean hasPaymentsForFarmer(String farmerId) {
        for (Payment payment : payments) {
            if (payment.getFarmerId().equalsIgnoreCase(farmerId)) return true;
        }
        return false;
    }
    public boolean updateFarmer(String farmerId, Farmer updated) {
        Farmer existing = findFarmerInternal(farmerId);
        if (existing == null) return false;

        String oldFarmerId = existing.getFarmerId();
        String newFarmerId = updated.getFarmerId();
        boolean renamed = !oldFarmerId.equalsIgnoreCase(newFarmerId);
        Farmer conflictingFarmer = findFarmerInternal(newFarmerId);
        if (conflictingFarmer != null && conflictingFarmer != existing) return false;

        User farmerUser = findUser(oldFarmerId);
        if (farmerUser != null && (farmerUser.getRole() != User.Role.FARMER
                || farmerUser.getLinkedFarmerId() == null
                || !farmerUser.getLinkedFarmerId().equalsIgnoreCase(oldFarmerId))) {
            farmerUser = null;
        }
        User conflictingUser = findUser(newFarmerId);
        if (renamed && conflictingUser != null) return false;

        ArrayList<User> linkedFarmerUsers = new ArrayList<>();
        ArrayList<User> updatedFarmerUsers = new ArrayList<>();
        if (renamed) {
            for (User user : users.values()) {
                if (user.getRole() == User.Role.FARMER && user.getLinkedFarmerId() != null
                        && user.getLinkedFarmerId().equalsIgnoreCase(oldFarmerId)) {
                    linkedFarmerUsers.add(user);
                    String username = user == farmerUser ? newFarmerId : user.getUsername();
                    updatedFarmerUsers.add(user.withIdentity(username, newFarmerId));
                }
            }
        }

        farmers.remove(existing);
        insertFarmer(copyFarmer(updated));
        if (renamed) {
            for (CollectionRecord record : collectionRecords) {
                if (record.getFarmerId().equalsIgnoreCase(oldFarmerId)) {
                    record.setFarmerId(newFarmerId);
                }
            }
            for (Payment payment : payments) {
                if (payment.getFarmerId().equalsIgnoreCase(oldFarmerId)) {
                    payment.setFarmerId(newFarmerId);
                }
            }
            for (int i = 0; i < linkedFarmerUsers.size(); i++) {
                removeUser(linkedFarmerUsers.get(i).getUsername());
                User updatedUser = updatedFarmerUsers.get(i);
                users.put(updatedUser.getUsername(), updatedUser);
            }
        }
        return true;
    }
    public boolean removeFarmer(String farmerId) {
        Farmer farmer = findFarmerInternal(farmerId);
        if (farmer == null || hasCollectionRecordsForFarmer(farmer.getFarmerId())
                || hasPaymentsForFarmer(farmer.getFarmerId())) return false;
        farmers.remove(farmer);
        users.values().removeIf(user -> user.getRole() == User.Role.FARMER
                && (user.getUsername().equalsIgnoreCase(farmer.getFarmerId())
                || farmer.getFarmerId().equalsIgnoreCase(user.getLinkedFarmerId())));
        return true;
    }
    public void addUser(User user) {
        if (user == null) throw new IllegalArgumentException("User is required.");
        if (findUser(user.getUsername()) != null) {
            throw new IllegalArgumentException("Username already exists.");
        }
        Farmer usernameFarmer = findFarmerInternal(user.getUsername());
        if (usernameFarmer != null
                && (user.getRole() != User.Role.FARMER
                || user.getLinkedFarmerId() == null
                || !usernameFarmer.getFarmerId().equalsIgnoreCase(user.getLinkedFarmerId()))) {
            throw new IllegalArgumentException("Username conflicts with an existing farmer ID.");
        }
        if (user.getRole() == User.Role.FARMER
                && (user.getLinkedFarmerId() == null || findFarmerInternal(user.getLinkedFarmerId()) == null)) {
            throw new IllegalArgumentException("Farmer account must reference an existing farmer.");
        }
        users.put(user.getUsername(), user);
    }
    public void removeUser(String username) {
        String matchingUsername = findUsernameKey(username);
        if (matchingUsername != null) users.remove(matchingUsername);
    }
    public User findUser(String username) {
        String matchingUsername = findUsernameKey(username);
        return matchingUsername == null ? null : users.get(matchingUsername);
    }

    private String findUsernameKey(String username) {
        if (username == null) return null;
        for (String existingUsername : users.keySet()) {
            if (existingUsername.equalsIgnoreCase(username)) return existingUsername;
        }
        return null;
    }

    public void addCollectionRecord(CollectionRecord record) {
        if (hasRecordId(record.getRecordId())) {
            throw new IllegalArgumentException("Collection record ID already exists.");
        }
        CollectionRecord storedRecord = copyRecord(record);
        validateCollectionReferences(storedRecord);
        collectionRecords.add(storedRecord);
        recentCollectionRecords.add(storedRecord);
        if (recentCollectionRecords.size() > 5) recentCollectionRecords.poll();
    }
    public CollectionRecord updateUnpaidCollectionRecord(CollectionRecord updated) {
        CollectionRecord validatedCopy = copyRecord(updated);
        for (CollectionRecord record : collectionRecords) {
            if (record.getRecordId().equalsIgnoreCase(updated.getRecordId())) {
                if (record.isPaid()) return null;
                validateCollectionReferences(validatedCopy);
                record.setFarmerId(validatedCopy.getFarmerId());
                record.setGradeName(validatedCopy.getGradeName());
                record.setDate(validatedCopy.getDate());
                record.setWeightAndRate(validatedCopy.getWeightKg(), validatedCopy.getRateAtTime());
                return copyRecord(record);
            }
        }
        return null;
    }

    private void validateCollectionReferences(CollectionRecord record) {
        if (findFarmerInternal(record.getFarmerId()) == null) {
            throw new IllegalArgumentException("Collection record must reference an existing farmer.");
        }
        if (!hasGradeName(record.getGradeName())) {
            throw new IllegalArgumentException("Collection record must reference an existing tea grade.");
        }
    }

    private boolean hasGradeName(String gradeName) {
        for (TeaGrade grade : grades) {
            if (grade != null && grade.getGradeName().equalsIgnoreCase(gradeName)) return true;
        }
        return false;
    }

    public Payment recordPaymentForFarmer(String farmerId, String paymentId, String date, String method) {
        Farmer farmer = findFarmerInternal(farmerId);
        if (farmer == null) {
            throw new IllegalArgumentException("Farmer was not found.");
        }
        double total = 0;
        for (CollectionRecord record : collectionRecords) {
            if (record.getFarmerId().equalsIgnoreCase(farmerId) && !record.isPaid()) {
                double amount = record.getAmount();
                if (!Double.isFinite(amount) || amount <= 0) {
                    throw new ArithmeticException("Unpaid collection amount must be positive and finite.");
                }
                total = addFinite(total, amount, "Unpaid collection total");
            }
        }
        if (total <= 0) {
            throw new IllegalArgumentException("This farmer has no unpaid balance.");
        }

        Payment payment = new Payment(paymentId, farmer.getFarmerId(), total, date, method);
        if (hasPaymentId(payment.getPaymentId())) {
            throw new IllegalArgumentException("Payment ID already exists.");
        }
        Payment storedPayment = copyPayment(payment);
        Payment returnedPayment = copyPayment(payment);
        payments.add(storedPayment);
        for (CollectionRecord record : collectionRecords) {
            if (record.getFarmerId().equalsIgnoreCase(farmer.getFarmerId()) && !record.isPaid()) {
                record.setPaid(true);
            }
        }
        return returnedPayment;
    }

    private static double addFinite(double total, double amount, String label) {
        double result = total + amount;
        if (!Double.isFinite(result)) {
            throw new ArithmeticException(label + " exceeds the finite numeric range.");
        }
        return result;
    }
    public boolean removeCollectionRecord(String recordId) {
        for (int i = 0; i < collectionRecords.size(); i++) {
            CollectionRecord record = collectionRecords.get(i);
            if (record.getRecordId().equalsIgnoreCase(recordId)) {
                if (record.isPaid()) {
                    throw new IllegalStateException(
                            "Paid collection records cannot be deleted because they are part of financial history.");
                }
                collectionRecords.remove(i);
                rebuildRecentCollectionQueue();
                return true;
            }
        }
        return false;
    }
    public void addPayment(Payment payment) {
        Payment storedPayment = copyPayment(payment);
        if (findFarmerInternal(storedPayment.getFarmerId()) == null) {
            throw new IllegalArgumentException("Payment must reference an existing farmer.");
        }
        if (hasPaymentId(storedPayment.getPaymentId())) {
            throw new IllegalArgumentException("Payment ID already exists.");
        }
        payments.add(storedPayment);
    }
    public long nextRecordNumber() {
        long candidate = collectionRecords.size() + 1L;
        while (hasRecordId(String.format("C%03d", candidate))) candidate++;
        return candidate;
    }
    public long nextPaymentNumber() {
        long candidate = payments.size() + 1L;
        while (hasPaymentId(String.format("P%03d", candidate))) candidate++;
        return candidate;
    }

    private boolean hasRecordId(String recordId) {
        for (CollectionRecord record : collectionRecords) {
            if (record.getRecordId().equalsIgnoreCase(recordId)) return true;
        }
        return false;
    }

    private boolean hasPaymentId(String paymentId) {
        for (Payment payment : payments) {
            if (payment.getPaymentId().equalsIgnoreCase(paymentId)) return true;
        }
        return false;
    }

    private Farmer findFarmerInternal(String farmerId) {
        for (Farmer farmer : farmers) {
            if (farmer.getFarmerId().equalsIgnoreCase(farmerId)) return farmer;
        }
        return null;
    }

    private Farmer copyFarmer(Farmer farmer) {
        return new Farmer(farmer.getFarmerId(), farmer.getFullName(), farmer.getPhone(),
                farmer.getVillageWard(), farmer.getJoinedDate());
    }

    private TeaGrade copyGrade(TeaGrade grade) {
        return new TeaGrade(grade.getGradeName(), grade.getRatePerKg());
    }

    private CollectionRecord copyRecord(CollectionRecord record) {
        return new CollectionRecord(record.getRecordId(), record.getFarmerId(), record.getGradeName(),
                record.getWeightKg(), record.getRateAtTime(), record.getDate(), record.isPaid());
    }

    private Payment copyPayment(Payment payment) {
        return new Payment(payment.getPaymentId(), payment.getFarmerId(), payment.getTotalAmount(),
                payment.getDate(), payment.getMethod());
    }

    private void rebuildRecentCollectionQueue() {
        recentCollectionRecords.clear();
        int firstRecentIndex = Math.max(0, collectionRecords.size() - 5);
        Set<String> addedRecordIds = new HashSet<>();
        for (int i = firstRecentIndex; i < collectionRecords.size(); i++) {
            CollectionRecord record = collectionRecords.get(i);
            if (addedRecordIds.add(record.getRecordId())) recentCollectionRecords.add(record);
        }
    }
}
