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

    public TeaGrade[] getGrades() { return grades.clone(); }
    public ArrayList<Farmer> getFarmers() { return new ArrayList<>(farmers); }
    public List<CollectionRecord> getCollectionRecords() { return new ArrayList<>(collectionRecords); }
    public Queue<CollectionRecord> getRecentCollectionRecords() {
        return new LinkedList<>(recentCollectionRecords);
    }
    public ArrayList<Payment> getPayments() { return new ArrayList<>(payments); }
    public HashMap<String, User> getUsers() { return new HashMap<>(users); }

    public void setGrade(int index, TeaGrade grade) { grades[index] = grade; }
    public void addFarmer(Farmer farmer) {
        int index = 0;
        while (index < farmers.size() && farmers.get(index).getFarmerId().compareToIgnoreCase(farmer.getFarmerId()) < 0) {
            index++;
        }
        farmers.add(index, farmer);
    }
    public boolean hasFarmerId(String farmerId) {
        for (Farmer farmer : farmers) {
            if (farmer.getFarmerId().equalsIgnoreCase(farmerId)) return true;
        }
        return false;
    }
    public Farmer findFarmer(String farmerId) {
        for (Farmer farmer : farmers) {
            if (farmer.getFarmerId().equalsIgnoreCase(farmerId)) return farmer;
        }
        return null;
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
        Farmer existing = findFarmer(farmerId);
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
        Farmer farmer = findFarmer(farmerId);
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
        collectionRecords.add(record);
        recentCollectionRecords.add(record);
        if (recentCollectionRecords.size() > 5) recentCollectionRecords.poll();
    }
    public boolean removeCollectionRecord(String recordId) {
        boolean removed = collectionRecords.removeIf(record -> record.getRecordId().equals(recordId));
        if (removed) rebuildRecentCollectionQueue();
        return removed;
    }
    public void removeCollectionRecordsForFarmer(String farmerId) {
        collectionRecords.removeIf(record -> record.getFarmerId().equalsIgnoreCase(farmerId));
        rebuildRecentCollectionQueue();
    }
    public void addPayment(Payment payment) { payments.add(payment); }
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
