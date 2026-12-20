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

    public void setGrade(int index, TeaGrade grade) { grades[index] = grade == null ? null : copyGrade(grade); }
    public boolean updateGradeRate(String gradeName, double rate) {
        if (!Double.isFinite(rate) || rate <= 0) {
            throw new IllegalArgumentException("Rate must be a positive number.");
        }
        for (TeaGrade grade : grades) {
            if (grade != null && grade.getGradeName().equals(gradeName)) {
                grade.setRatePerKg(rate);
                return true;
            }
        }
        return false;
    }
    public void addFarmer(Farmer farmer) {
        Farmer storedFarmer = copyFarmer(farmer);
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
        if (renamed && (hasFarmerId(newFarmerId) || findUser(newFarmerId) != null)) return false;

        User farmerUser = renamed ? findUser(oldFarmerId) : null;
        User renamedUser = farmerUser == null ? null : farmerUser.withIdentity(newFarmerId, newFarmerId);

        farmers.remove(existing);
        addFarmer(updated);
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
            if (farmerUser != null) {
                users.remove(farmerUser.getUsername());
                users.put(renamedUser.getUsername(), renamedUser);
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
    public void addUser(User user) { users.put(user.getUsername(), user); }
    public void removeUser(String username) { users.remove(username); }
    public User findUser(String username) { return users.get(username); }
    public void addCollectionRecord(CollectionRecord record) {
        if (hasRecordId(record.getRecordId())) {
            throw new IllegalArgumentException("Collection record ID already exists.");
        }
        CollectionRecord storedRecord = copyRecord(record);
        collectionRecords.add(storedRecord);
        recentCollectionRecords.add(storedRecord);
        if (recentCollectionRecords.size() > 5) recentCollectionRecords.poll();
    }
    public CollectionRecord updateUnpaidCollectionRecord(CollectionRecord updated) {
        CollectionRecord validatedCopy = copyRecord(updated);
        for (CollectionRecord record : collectionRecords) {
            if (record.getRecordId().equals(updated.getRecordId())) {
                if (record.isPaid()) return null;
                record.setFarmerId(validatedCopy.getFarmerId());
                record.setGradeName(validatedCopy.getGradeName());
                record.setWeightKg(validatedCopy.getWeightKg());
                record.setRateAtTime(validatedCopy.getRateAtTime());
                record.setDate(validatedCopy.getDate());
                return copyRecord(record);
            }
        }
        return null;
    }
    public double markUnpaidCollectionRecordsPaid(String farmerId) {
        double total = 0;
        for (CollectionRecord record : collectionRecords) {
            if (record.getFarmerId().equalsIgnoreCase(farmerId) && !record.isPaid()) {
                total += record.getAmount();
            }
        }
        if (total > 0) {
            for (CollectionRecord record : collectionRecords) {
                if (record.getFarmerId().equalsIgnoreCase(farmerId) && !record.isPaid()) {
                    record.setPaid(true);
                }
            }
        }
        return total;
    }
    public boolean removeCollectionRecord(String recordId) {
        for (int i = 0; i < collectionRecords.size(); i++) {
            CollectionRecord record = collectionRecords.get(i);
            if (record.getRecordId().equals(recordId)) {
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
    public void addPayment(Payment payment) { payments.add(copyPayment(payment)); }
    public long nextRecordNumber() {
        long candidate = collectionRecords.size() + 1L;
        while (hasRecordId(String.format("C%03d", candidate))) candidate++;
        return candidate;
    }
    public long nextPaymentNumber() { return payments.size() + 1L; }

    private boolean hasRecordId(String recordId) {
        for (CollectionRecord record : collectionRecords) {
            if (record.getRecordId().equals(recordId)) return true;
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
