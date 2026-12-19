package controller;

import model.CollectionRecord;
import model.DataStore;
import model.Farmer;
import model.SeedData;
import model.User;

public final class LedgerControllerTest {
    private LedgerControllerTest() { }

    public static void main(String[] args) {
        DataStore store = new DataStore();
        SeedData.load(store);
        LedgerController controller = new LedgerController(store);

        expectSecurityException("unauthenticated farmer mutation",
                () -> controller.addFarmer("F013", "Test Farmer", "9812345613", "Ilam", "2026-01-01"));
        check(controller.authenticate("admin", "wrong", User.Role.ADMIN) == null, "invalid password");
        check(controller.authenticate("admin", "admin123", User.Role.FARMER) == null, "invalid role");
        User admin = controller.authenticate("admin", "admin123", User.Role.ADMIN);
        check(admin != null && controller.isAuthenticated(admin), "admin login");
        check(controller.getFarmers().size() == 12, "admin can retrieve farmer list");
        check(!controller.getCollectionRecords().isEmpty(), "admin can retrieve collection records");
        check(!controller.getPayments().isEmpty(), "admin can retrieve payments");
        controller.addFarmer("F013", "Test Farmer", "9812345613", "Ilam", "2026-01-01");
        controller.updateFarmer("F013", "F014", "Updated Farmer", "9812345614", "Ilam", "2026-01-02");
        CollectionRecord adminRecord = controller.addCollection("F014", "Premium", 2, "2026-01-03");
        CollectionRecord updatedRecord = controller.updateCollection(
                adminRecord.getRecordId(), "F014", "Grade A", 3, "2026-01-04");
        check(updatedRecord.getAmount() == 225, "admin can update an unpaid collection");
        controller.deleteCollection(updatedRecord.getRecordId());
        CollectionRecord payableRecord = controller.addCollection("F014", "Premium", 2, "2026-01-03");
        check(controller.payFarmer("F014", "Cash").getTotalAmount() > 0, "admin can record a payment");
        expectIllegalArgumentException("paid collection cannot be changed",
                () -> controller.updateCollection(payableRecord.getRecordId(), "F014",
                        "Grade A", 3, "2026-01-04"));
        controller.deleteFarmer("F014");
        controller.logout();
        check(!controller.isAuthenticated(admin), "logout clears session");

        check(controller.authenticate(null, "1234", User.Role.FARMER) == null, "null username");
        check(controller.authenticate(" ", "1234", User.Role.FARMER) == null, "blank username");
        check(controller.authenticate("F001", "", User.Role.FARMER) == null, "blank password");
        User farmer = controller.authenticate("F001", "1234", User.Role.FARMER);
        check(farmer != null && farmer.getRole() == User.Role.FARMER, "farmer login");
        Farmer ownProfile = controller.getFarmer("F001");
        check("F001".equals(ownProfile.getFarmerId()), "farmer can retrieve own profile");
        ownProfile.setFullName("Changed outside controller");
        check("Sita Rai".equals(controller.getFarmer("F001").getFullName()), "farmer profile retrieval returns copies");
        controller.getGrades()[0].setRatePerKg(1);
        check(controller.getRate("Premium") == 90, "grade retrieval returns copies");
        CollectionRecord returnedRecord = controller.getRecordsForFarmer("F001").get(0);
        boolean originalPaidState = returnedRecord.isPaid();
        returnedRecord.setPaid(!originalPaidState);
        check(controller.getRecordsForFarmer("F001").get(0).isPaid() == originalPaidState,
                "farmer record retrieval returns copies");
        check(controller.getFarmerTotals("F001").length == 3, "farmer can retrieve own totals");
        expectSecurityException("foreign farmer profile", () -> controller.getFarmer("F002"));
        expectSecurityException("foreign farmer records", () -> controller.getRecordsForFarmer("F002"));
        expectSecurityException("foreign farmer totals", () -> controller.getFarmerTotals("F002"));

        expectSecurityException("add farmer", () ->
                controller.addFarmer("F013", "Test Farmer", "9812345613", "Ilam", "2026-01-01"));
        expectSecurityException("update farmer", () ->
                controller.updateFarmer("F001", "F001", "Sita Rai", "9812345601", "Ilam", "2026-01-01"));
        expectSecurityException("delete farmer", () -> controller.deleteFarmer("F001"));
        expectSecurityException("manage grades", () -> controller.updateGradeRate("Premium", 100));
        expectSecurityException("add collection", () ->
                controller.addCollection("F001", "Premium", 10, "2026-01-01"));
        expectSecurityException("update collection", () ->
                controller.updateCollection("C001", "F001", "Premium", 10, "2026-01-01"));
        expectSecurityException("delete collection", () -> controller.deleteCollection("C001"));
        expectSecurityException("record payment", () -> controller.payFarmer("F001", "Cash"));
        expectSecurityException("read all farmers", controller::getFarmers);
        expectSecurityException("read all collections", controller::getCollectionRecords);
        expectSecurityException("read payment history", controller::getPayments);
        expectSecurityException("search farmers", () -> controller.searchFarmersByName("Sita"));
        expectSecurityException("sort farmers", () -> controller.sortFarmersByName(true));
        expectSecurityException("search collections", () -> controller.searchCollectionsByDate("2026-01-01"));
        expectSecurityException("sort collections", () -> controller.sortCollections("date", true));
        expectSecurityException("read payment balances", controller::getPendingBalances);
        expectSecurityException("read overview totals", controller::getTodayTotals);
        expectSecurityException("read latest records", () -> controller.getLatestRecords(5));

        controller.logout();
        expectSecurityException("farmer reads after logout", () -> controller.getRecordsForFarmer("F001"));
        System.out.println("Ledger controller checks passed.");
    }

    private static void expectSecurityException(String name, Runnable operation) {
        try {
            operation.run();
        } catch (SecurityException exception) {
            return;
        }
        throw new IllegalStateException("Failed: " + name);
    }

    private static void expectIllegalArgumentException(String name, Runnable operation) {
        try {
            operation.run();
        } catch (IllegalArgumentException exception) {
            return;
        }
        throw new IllegalStateException("Failed: " + name);
    }

    private static void check(boolean condition, String name) {
        if (!condition) throw new IllegalStateException("Failed: " + name);
    }
}
