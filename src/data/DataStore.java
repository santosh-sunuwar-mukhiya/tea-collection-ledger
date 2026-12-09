package data;

import model.CollectionRecord;
import model.Farmer;
import model.Payment;
import model.TeaGrade;
import model.User;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedList;

public class DataStore {
    private final TeaGrade[] grades = new TeaGrade[4];
    private final ArrayList<Farmer> farmers = new ArrayList<>();
    private final LinkedList<CollectionRecord> collectionRecords = new LinkedList<>();
    private final ArrayList<Payment> payments = new ArrayList<>();
    private final HashMap<String, User> users = new HashMap<>();

    public TeaGrade[] getGrades() { return grades.clone(); }
    public ArrayList<Farmer> getFarmers() { return new ArrayList<>(farmers); }
    public LinkedList<CollectionRecord> getCollectionRecords() { return new LinkedList<>(collectionRecords); }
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
    public boolean updateFarmer(String farmerId, Farmer updated) {
        for (int i = 0; i < farmers.size(); i++) {
            if (farmers.get(i).getFarmerId().equalsIgnoreCase(farmerId)) {
                farmers.remove(i);
                addFarmer(updated);
                return true;
            }
        }
        return false;
    }
    public boolean removeFarmer(String farmerId) {
        for (int i = 0; i < farmers.size(); i++) {
            if (farmers.get(i).getFarmerId().equalsIgnoreCase(farmerId)) {
                farmers.remove(i);
                users.remove(farmerId);
                return true;
            }
        }
        return false;
    }
    public void addUser(User user) { users.put(user.getUsername(), user); }
    public void removeUser(String username) { users.remove(username); }
    public User findUser(String username) { return users.get(username); }
    public void addCollectionRecord(CollectionRecord record) { collectionRecords.add(record); }
    public boolean removeCollectionRecord(String recordId) {
        return collectionRecords.removeIf(record -> record.getRecordId().equals(recordId));
    }
    public void removeCollectionRecordsForFarmer(String farmerId) {
        collectionRecords.removeIf(record -> record.getFarmerId().equalsIgnoreCase(farmerId));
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
}
