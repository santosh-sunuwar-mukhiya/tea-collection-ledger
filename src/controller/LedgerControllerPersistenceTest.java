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
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;

public final class LedgerControllerPersistenceTest {
    private LedgerControllerPersistenceTest() { }

    public static void main(String[] args) throws IOException {
        Path directory = Files.createTempDirectory("ledger-controller-persistence-test-");
        Path snapshot = directory.resolve("ledger.properties");
        try {
            verifyCopy();
            verifyRecentQueueCopyRelationships();
            verifySuccessfulPersistence(snapshot);
            verifyFailedPersistence(directory);
            verifyPersistenceConstructorValidation();
            verifyInMemoryConstructor();
            System.out.println("Ledger controller persistence checks passed.");
        } finally {
            try (java.util.stream.Stream<Path> paths = Files.walk(directory)) {
                for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                    Files.deleteIfExists(path);
                }
            }
        }
    }

    private static void verifyCopy() {
        DataStore original = new DataStore();
        SeedData.load(original);
        DataStore copy = original.copy();

        TeaGrade[] grades = copy.getGrades();
        check(grades.length == 4, "copy preserves four grade slots");
        check(copy.getFarmers().size() == original.getFarmers().size(), "copy preserves farmers");
        List<CollectionRecord> originalRecords = original.getCollectionRecords();
        List<CollectionRecord> copiedRecords = copy.getCollectionRecords();
        check(copiedRecords.size() == originalRecords.size(), "copy preserves collection count");
        for (int i = 0; i < copiedRecords.size(); i++) {
            check(copiedRecords.get(i).getRecordId().equals(originalRecords.get(i).getRecordId()),
                    "copy preserves collection insertion order at " + i);
        }
        check(copy.getPayments().size() == original.getPayments().size(), "copy preserves payments");
        check(copy.findUser("admin").passwordMatches("admin123"), "copy retains user authentication");
        check(copy.getRecentCollectionRecords().size() == 5, "copy reconstructs recent queue");

        DataStoreState originalState = stateOf(original);

        Farmer originalFarmer = original.findFarmer("F001");
        Farmer updatedFarmer = new Farmer(originalFarmer.getFarmerId(), "Changed",
                originalFarmer.getPhone(), originalFarmer.getVillageWard(), originalFarmer.getJoinedDate());
        check(copy.updateFarmer(originalFarmer.getFarmerId(), updatedFarmer),
                "candidate farmer is updated through DataStore");
        check(stateOf(original).equals(originalState), "candidate farmer update leaves original unchanged");

        CollectionRecord originalUnpaidRecord = originalRecords.stream()
                .filter(record -> !record.isPaid())
                .findFirst()
                .orElseThrow();
        CollectionRecord updatedRecord = new CollectionRecord(
                originalUnpaidRecord.getRecordId(), originalUnpaidRecord.getFarmerId(),
                originalUnpaidRecord.getGradeName(), originalUnpaidRecord.getWeightKg() + 1,
                originalUnpaidRecord.getRateAtTime(), "2026-01-01", false);
        check(copy.updateUnpaidCollectionRecord(updatedRecord) != null,
                "candidate unpaid collection is updated through DataStore");
        check(stateOf(original).equals(originalState), "candidate collection update leaves original unchanged");

        String paymentFarmerId = originalUnpaidRecord.getFarmerId();
        int originalPaymentCount = original.getPayments().size();
        List<String> originalRecentQueue = recentQueueIds(original);
        Payment candidatePayment = copy.recordPaymentForFarmer(
                paymentFarmerId, String.format("P%03d", copy.nextPaymentNumber()), "2026-01-01", "Cash");
        check(candidatePayment != null && copy.getPayments().size() == originalPaymentCount + 1,
                "candidate payment is processed through DataStore");
        List<String> candidateUnpaidIds = originalRecords.stream()
                .filter(record -> !record.isPaid())
                .filter(record -> record.getFarmerId().equalsIgnoreCase(paymentFarmerId))
                .map(CollectionRecord::getRecordId)
                .toList();
        check(!candidateUnpaidIds.isEmpty()
                        && candidateUnpaidIds.stream().allMatch(id -> recordById(copy, id).isPaid()),
                "candidate payment marks the farmer's unpaid records paid");
        check(original.getPayments().size() == originalPaymentCount,
                "candidate payment leaves original payment count unchanged");
        check(originalRecords.stream().filter(record -> !record.isPaid())
                        .allMatch(record -> !recordById(original, record.getRecordId()).isPaid()),
                "candidate payment leaves previously unpaid original records unpaid");
        check(recentQueueIds(original).equals(originalRecentQueue),
                "candidate payment leaves original Recent Queue unchanged");
        check(stateOf(original).equals(originalState), "candidate payment leaves original unchanged");

        double originalRate = original.getGrades()[0].getRatePerKg();
        check(copy.updateGradeRate("Premium", 99), "candidate grade rate is updated through DataStore");
        check(original.getGrades()[0].getRatePerKg() == originalRate,
                "candidate grade rate update leaves original unchanged");
        check(stateOf(original).equals(originalState), "candidate grade update leaves original unchanged");

        copy.removeUser("F001");
        check(copy.findUser("F001") == null, "candidate user is removed");
        check(original.findUser("F001") != null, "candidate user removal leaves original unchanged");
        check(stateOf(original).equals(originalState), "candidate user removal leaves original unchanged");
    }

    private static void verifyRecentQueueCopyRelationships() {
        DataStore original = new DataStore();
        original.addFarmer(new Farmer("F001", "Queue Farmer", "9812345678",
                "Ilam", "2026-01-01"));
        original.setGrade(0, new TeaGrade("Premium", 80));
        for (int i = 1; i <= 6; i++) {
            original.addCollectionRecord(new CollectionRecord(
                    String.format("C%03d", i), "F001", "Premium", i, 80,
                    String.format("2026-01-%02d", i), false));
        }

        DataStore candidate = original.copy();
        CollectionState originalSixthRecord = collectionState(recordById(original, "C006"));
        List<CollectionState> originalRecentQueue = recentQueueStates(original);
        List<String> expectedRecentIds = List.of("C002", "C003", "C004", "C005", "C006");
        check(recentQueueIds(original).equals(expectedRecentIds),
                "original Recent Queue contains the last five records in insertion order");

        CollectionRecord updatedSixthRecord = new CollectionRecord(
                "C006", "F001", "Premium", 12, 95, "2026-02-06", false);
        check(candidate.updateUnpaidCollectionRecord(updatedSixthRecord) != null,
                "candidate sixth unpaid collection is updated");

        CollectionRecord updatedCollectionRecord = recordById(candidate, "C006");
        check(updatedCollectionRecord.getWeightKg() == 12
                        && updatedCollectionRecord.getRateAtTime() == 95
                        && updatedCollectionRecord.getDate().equals("2026-02-06"),
                "updated fields are visible in candidate collection records");
        CollectionRecord updatedRecentRecord = candidate.getRecentCollectionRecords().stream()
                .filter(record -> record.getRecordId().equals("C006"))
                .findFirst()
                .orElseThrow();
        check(updatedRecentRecord.getWeightKg() == 12
                        && updatedRecentRecord.getRateAtTime() == 95
                        && updatedRecentRecord.getDate().equals("2026-02-06"),
                "updated fields are visible in candidate Recent Queue");
        check(collectionState(recordById(original, "C006")).equals(originalSixthRecord),
                "candidate update leaves original collection record unchanged");
        check(recentQueueStates(original).equals(originalRecentQueue),
                "candidate update leaves original Recent Queue unchanged");
        check(candidate.getRecentCollectionRecords().size() == 5
                        && recentQueueIds(candidate).equals(expectedRecentIds),
                "candidate Recent Queue contains exactly the last five records in insertion order");
    }

    private static void verifySuccessfulPersistence(Path snapshot) throws IOException {
        DataStore store = new DataStore();
        SeedData.load(store);
        LedgerController controller = new LedgerController(store, snapshot.toFile());
        User admin = controller.authenticate("admin", "admin123", User.Role.ADMIN);
        check(admin != null, "persistence test administrator authenticates");

        controller.updateGradeRate("Premium", 100);
        check(LedgerFileStore.load(snapshot.toFile()).getGrades()[0].getRatePerKg() == 100,
                "grade change is persisted");

        controller.addFarmer("F013", "Persistence Farmer", "9812345613", "Ilam", "2026-01-01");
        check(LedgerFileStore.load(snapshot.toFile()).findFarmer("F013") != null,
                "farmer creation is persisted");

        controller.updateFarmer("F013", "F014", "Updated Farmer", "9812345614", "Ilam", "2026-01-02");
        check(LedgerFileStore.load(snapshot.toFile()).findFarmer("F014") != null,
                "farmer rename is persisted");

        CollectionRecord added = controller.addCollection("F014", "Premium", 2.5, "2026-01-03");
        check(LedgerFileStore.load(snapshot.toFile()).getCollectionRecords().stream()
                        .anyMatch(record -> record.getRecordId().equals(added.getRecordId())),
                "collection creation is persisted");

        CollectionRecord updated = controller.updateCollection(
                added.getRecordId(), "F014", "Grade A", 3, "2026-01-04");
        check(LedgerFileStore.load(snapshot.toFile()).getCollectionRecords().stream()
                        .anyMatch(record -> record.getRecordId().equals(updated.getRecordId())
                                && record.getWeightKg() == 3),
                "collection update is persisted");

        controller.deleteCollection(updated.getRecordId());
        check(LedgerFileStore.load(snapshot.toFile()).getCollectionRecords().stream()
                        .noneMatch(record -> record.getRecordId().equals(updated.getRecordId())),
                "collection deletion is persisted");

        CollectionRecord payable = controller.addCollection(
                "F014", "Premium", 2.5, "2026-01-05");
        Payment payment = controller.payFarmer("F014", "Cash");
        DataStore afterPayment = LedgerFileStore.load(snapshot.toFile());
        check(afterPayment.getPayments().stream()
                        .anyMatch(item -> item.getPaymentId().equals(payment.getPaymentId())),
                "payment is persisted");
        check(afterPayment.getCollectionRecords().stream()
                        .filter(record -> record.getRecordId().equals(payable.getRecordId()))
                        .allMatch(CollectionRecord::isPaid),
                "payment marks collections paid in snapshot");

        controller.addFarmer("F015", "Delete Me", "9812345615", "Ilam", "2026-01-06");
        controller.deleteFarmer("F015");
        check(LedgerFileStore.load(snapshot.toFile()).findFarmer("F015") == null,
                "farmer deletion is persisted");
    }

    private static void verifyFailedPersistence(Path directory) throws IOException {
        Path blocker = Files.createTempFile(directory, "ledger-blocker-", ".tmp");
        File invalidDestination = blocker.resolve("ledger.properties").toFile();
        DataStore store = new DataStore();
        SeedData.load(store);
        store.addFarmer(new Farmer("F013", "Delete Failure Farmer", "9812345613",
                "Ilam", "2026-01-01"));
        store.addUser(new User("F013", "1234", User.Role.FARMER, "F013"));
        LedgerController controller = new LedgerController(store, invalidDestination);
        controller.authenticate("admin", "admin123", User.Role.ADMIN);

        int farmerCount = store.getFarmers().size();
        expectUnchecked(() -> controller.addFarmer(
                        "F014", "Failed Farmer", "9812345614", "Ilam", "2026-01-01"),
                "failed farmer creation");
        check(store.getFarmers().size() == farmerCount
                        && store.findFarmer("F014") == null && store.findUser("F014") == null,
                "failed farmer creation leaves active state unchanged");

        int recordCount = store.getCollectionRecords().size();
        int queueSize = store.getRecentCollectionRecords().size();
        expectUnchecked(() -> controller.addCollection(
                        "F001", "Premium", 2.5, "2026-02-01"),
                "failed collection creation");
        check(store.getCollectionRecords().size() == recordCount
                        && store.getRecentCollectionRecords().size() == queueSize,
                "failed collection creation leaves records and queue unchanged");

        double oldRate = store.getGrades()[0].getRatePerKg();
        expectUnchecked(() -> controller.updateGradeRate("Premium", 123),
                "failed grade change");
        check(store.getGrades()[0].getRatePerKg() == oldRate,
                "failed grade change preserves previous rate");

        List<PaymentState> paymentHistoryBefore = paymentStates(store.getPayments());
        List<CollectionStatus> paidStatesBefore = collectionStatuses(store.getCollectionRecords());
        List<String> recentQueueBeforePayment = recentQueueIds(store);
        expectUnchecked(() -> controller.payFarmer("F001", "Cash"),
                "failed payment");
        check(store.getPayments().size() == paymentHistoryBefore.size(),
                "failed payment creates no new payment");
        check(paymentStates(store.getPayments()).equals(paymentHistoryBefore),
                "failed payment preserves complete payment history");
        check(collectionStatuses(store.getCollectionRecords()).equals(paidStatesBefore),
                "failed payment preserves every collection paid status");
        check(recentQueueIds(store).equals(recentQueueBeforePayment),
                "failed payment preserves Recent Queue IDs and insertion order");

        CollectionRecord beforeRename = store.getCollectionRecords().get(0);
        Payment beforeRenamePayment = store.getPayments().isEmpty()
                ? null : store.getPayments().get(0);
        expectUnchecked(() -> controller.updateFarmer(
                        "F001", "F020", "Failed Rename", "9812345601", "Ilam", "2026-01-01"),
                "failed farmer rename");
        check(store.findFarmer("F001") != null && store.findFarmer("F020") == null,
                "failed rename preserves farmer ID");
        check(store.getCollectionRecords().get(0).getFarmerId()
                        .equals(beforeRename.getFarmerId()),
                "failed rename preserves collection relationships");
        if (beforeRenamePayment != null) {
            check(store.getPayments().get(0).getFarmerId()
                            .equals(beforeRenamePayment.getFarmerId()),
                    "failed rename preserves payment relationships");
        }

        int deleteCount = store.getCollectionRecords().size();
        String unpaidRecordId = store.getCollectionRecords().stream()
                .filter(record -> !record.isPaid())
                .findFirst()
                .orElseThrow()
                .getRecordId();
        expectUnchecked(() -> controller.deleteCollection(unpaidRecordId),
                "failed collection deletion");
        check(store.getCollectionRecords().size() == deleteCount,
                "failed collection deletion preserves records");

        CollectionRecord recordToUpdate = store.getCollectionRecords().stream()
                .filter(record -> !record.isPaid())
                .findFirst()
                .orElseThrow();
        CollectionState recordBeforeUpdate = collectionState(recordToUpdate);
        List<CollectionState> queueBeforeUpdate = recentQueueStates(store);
        expectUnchecked(() -> controller.updateCollection(
                        recordToUpdate.getRecordId(), "F002", "Grade B",
                        recordToUpdate.getWeightKg() + 1, "2026-02-02"),
                "failed collection update");
        check(collectionState(recordById(store, recordToUpdate.getRecordId())).equals(recordBeforeUpdate),
                "failed collection update preserves all original record fields");
        check(recentQueueStates(store).equals(queueBeforeUpdate),
                "failed collection update preserves Recent Queue");

        Farmer farmerBeforeDelete = store.findFarmer("F013");
        List<String> collectionRelationshipsBeforeDelete = collectionRelationships(store);
        List<String> paymentRelationshipsBeforeDelete = paymentRelationships(store);
        List<UserRelationship> userRelationshipsBeforeDelete = userRelationships(store);
        expectUnchecked(() -> controller.deleteFarmer("F013"), "failed farmer deletion");
        check(farmerState(store.findFarmer("F013")).equals(farmerState(farmerBeforeDelete)),
                "failed farmer deletion preserves farmer");
        check(store.findUser("F013") != null,
                "failed farmer deletion preserves farmer account");
        check(collectionRelationships(store).equals(collectionRelationshipsBeforeDelete)
                        && paymentRelationships(store).equals(paymentRelationshipsBeforeDelete)
                        && userRelationships(store).equals(userRelationshipsBeforeDelete),
                "failed farmer deletion preserves existing relationships");

        Files.deleteIfExists(blocker);
    }

    private static void verifyPersistenceConstructorValidation() {
        try {
            new LedgerController(new DataStore(), null);
        } catch (IllegalArgumentException expected) {
            return;
        }
        throw new IllegalStateException("Failed: persistence constructor must reject a null file");
    }

    private static void verifyInMemoryConstructor() {
        DataStore store = new DataStore();
        SeedData.load(store);
        LedgerController controller = new LedgerController(store);
        controller.authenticate("admin", "admin123", User.Role.ADMIN);
        controller.addFarmer("F013", "Memory Farmer", "9812345613", "Ilam", "2026-01-01");
        check(store.findFarmer("F013") != null,
                "in-memory constructor remains backwards compatible");
    }

    private static void expectUnchecked(Runnable operation, String name) {
        try {
            operation.run();
        } catch (UncheckedIOException expected) {
            check(expected.getMessage() != null
                            && expected.getMessage().contains("not applied"),
                    name + " reports a clear UncheckedIOException");
            return;
        }
        throw new IllegalStateException("Failed: expected UncheckedIOException for " + name);
    }

    private static void check(boolean condition, String name) {
        if (!condition) throw new IllegalStateException("Failed: " + name);
    }

    private static DataStoreState stateOf(DataStore store) {
        List<GradeState> grades = new java.util.ArrayList<>();
        for (TeaGrade grade : store.getGrades()) {
            grades.add(grade == null ? null : new GradeState(grade.getGradeName(), grade.getRatePerKg()));
        }
        return new DataStoreState(grades, store.getFarmers().stream().map(LedgerControllerPersistenceTest::farmerState)
                .toList(), store.getCollectionRecords().stream()
                .map(LedgerControllerPersistenceTest::collectionState).toList(),
                paymentStates(store.getPayments()), userRelationships(store),
                recentQueueStates(store));
    }

    private static FarmerState farmerState(Farmer farmer) {
        return new FarmerState(farmer.getFarmerId(), farmer.getFullName(), farmer.getPhone(),
                farmer.getVillageWard(), farmer.getJoinedDate());
    }

    private static CollectionState collectionState(CollectionRecord record) {
        return new CollectionState(record.getRecordId(), record.getFarmerId(), record.getGradeName(),
                record.getWeightKg(), record.getRateAtTime(), record.getDate(), record.isPaid());
    }

    private static CollectionRecord recordById(DataStore store, String recordId) {
        return store.getCollectionRecords().stream()
                .filter(record -> record.getRecordId().equals(recordId))
                .findFirst()
                .orElseThrow();
    }

    private static List<PaymentState> paymentStates(List<Payment> payments) {
        return payments.stream()
                .map(payment -> new PaymentState(payment.getPaymentId(), payment.getFarmerId(),
                        payment.getTotalAmount(), payment.getDate(), payment.getMethod()))
                .toList();
    }

    private static List<CollectionStatus> collectionStatuses(List<CollectionRecord> records) {
        return records.stream()
                .map(record -> new CollectionStatus(record.getRecordId(), record.isPaid()))
                .toList();
    }

    private static List<CollectionState> recentQueueStates(DataStore store) {
        return store.getRecentCollectionRecords().stream()
                .map(LedgerControllerPersistenceTest::collectionState)
                .toList();
    }

    private static List<String> recentQueueIds(DataStore store) {
        return store.getRecentCollectionRecords().stream()
                .map(CollectionRecord::getRecordId)
                .toList();
    }

    private static List<String> collectionRelationships(DataStore store) {
        return store.getCollectionRecords().stream()
                .map(record -> record.getRecordId() + ":" + record.getFarmerId())
                .toList();
    }

    private static List<String> paymentRelationships(DataStore store) {
        return store.getPayments().stream()
                .map(payment -> payment.getPaymentId() + ":" + payment.getFarmerId())
                .toList();
    }

    private static List<UserRelationship> userRelationships(DataStore store) {
        return store.getUsers().values().stream()
                .map(user -> new UserRelationship(
                        user.getUsername(), user.getRole(), user.getLinkedFarmerId()))
                .sorted(java.util.Comparator.comparing(UserRelationship::username))
                .toList();
    }

    private record DataStoreState(List<GradeState> grades, List<FarmerState> farmers,
                                  List<CollectionState> records, List<PaymentState> payments,
                                  List<UserRelationship> users, List<CollectionState> recentRecords) { }
    private record GradeState(String gradeName, double ratePerKg) { }
    private record FarmerState(String farmerId, String fullName, String phone,
                               String villageWard, String joinedDate) { }
    private record CollectionState(String recordId, String farmerId, String gradeName,
                                  double weightKg, double rateAtTime, String date, boolean paid) { }
    private record PaymentState(String paymentId, String farmerId, double totalAmount,
                                String date, String method) { }
    private record CollectionStatus(String recordId, boolean paid) { }
    private record UserRelationship(String username, User.Role role, String linkedFarmerId) { }
}
