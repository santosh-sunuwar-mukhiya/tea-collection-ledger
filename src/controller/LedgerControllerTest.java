package controller;

import model.CollectionRecord;
import model.DataStore;
import model.Farmer;
import model.Payment;
import model.SeedData;
import model.TeaGrade;
import model.User;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Queue;

public final class LedgerControllerTest {
    private LedgerControllerTest() { }

    public static void main(String[] args) {
        DataStore store = new DataStore();
        SeedData.load(store);
        verifyFarmerModelInvariants();
        verifyTeaGradeModelInvariants();
        verifyPaymentModelInvariants();
        check(store.getFarmers().size() == 12 && store.getCollectionRecords().size() == 56
                        && store.getPayments().size() > 0,
                "SeedData loads valid farmers, collections, and payments");
        verifyCollectionRecordInvariants(store);
        verifyDataStoreDefensiveCopies();
        verifyDataStoreIntegrity();
        verifyPaymentTransactions();
        verifyControlledMutations();
        verifyRecentQueueStorage();
        verifyRecentQueueDeletionReplenishment();
        verifyCollectionDeletionProtection();
        verifyFarmerIdentityRenameAndDeletion();
        verifyAuthenticationAndSessions();
        verifyFarmerLoginLifecycle();
        LedgerController controller = new LedgerController(store);

        expectSecurityException("unauthenticated farmer mutation",
                () -> controller.addFarmer("F013", "Test Farmer", "9812345613", "Ilam", "2026-01-01"));
        User admin = controller.authenticateAdmin("admin", "admin123");
        check(admin != null && controller.isAuthenticated(admin), "admin login");
        check(controller.getFarmers().size() == 12, "admin can retrieve farmer list");
        check(controller.getCollectionRecords().size() == 56, "seed data contains 56 collection records");
        check(!controller.getPayments().isEmpty(), "admin can retrieve payments");
        ArrayList<CollectionRecord> latest = controller.getLatestRecords(5);
        check(latest.size() == 5 && latest.get(0).getRecordId().equals("C056")
                        && latest.get(4).getRecordId().equals("C052"),
                "latest records are returned newest first");
        check(controller.getLatestRecords(0).isEmpty(), "zero latest-record count returns empty list");
        check(controller.getLatestRecords(-3).isEmpty(), "negative latest-record count returns empty list");
        check(controller.getLatestRecords(20).size() == 5, "latest records are capped at five");
        latest.get(0).setWeightKg(999);
        check(controller.getLatestRecords(1).get(0).getWeightKg() != 999,
                "latest-record retrieval returns defensive copies");
        controller.addFarmer("F013", "Test Farmer", "9812345613", "Ilam", "2026-01-01");
        controller.updateFarmer("F013", "F014", "Updated Farmer", "9812345614", "Ilam", "2026-01-02");
        CollectionRecord adminRecord = controller.addCollection("F014", "Premium", 2, "2026-01-03");
        CollectionRecord updatedRecord = controller.updateCollection(
                adminRecord.getRecordId(), "F014", "Grade A", 3, "2026-01-04");
        check(updatedRecord.getAmount() == 225, "admin can update an unpaid collection");
        check(countRecentRecords(store.getRecentCollectionRecords(), updatedRecord.getRecordId()) == 1,
                "updating a collection does not duplicate its queue entry");
        controller.deleteCollection(updatedRecord.getRecordId());
        checkRecentQueueMatchesTail(store, "recent queue matches collection tail after controller deletion");
        CollectionRecord payableRecord = controller.addCollection("F014", "Premium", 2, "2026-01-03");
        check(controller.payFarmer("F014", "Cash").getTotalAmount() > 0, "admin can record a payment");
        expectIllegalArgumentException("paid collection cannot be changed",
                () -> controller.updateCollection(payableRecord.getRecordId(), "F014",
                        "Grade A", 3, "2026-01-04"));
        int collectionCountBeforeBlockedDeletion = store.getCollectionRecords().size();
        int paymentCountBeforeBlockedDeletion = store.getPayments().size();
        expectIllegalArgumentExceptionMessage("collection records",
                () -> controller.deleteFarmer("F014"));
        check(store.findFarmer("F014") != null, "farmer with payment history remains after blocked deletion");
        check(store.getCollectionRecords().size() == collectionCountBeforeBlockedDeletion
                        && store.getPayments().size() == paymentCountBeforeBlockedDeletion,
                "blocked deletion preserves collection and payment history");
        checkRecentQueueMatchesTail(store, "recent queue remains consistent after blocked farmer deletion");
        controller.logout();
        check(!controller.isAuthenticated(admin), "logout clears session");

        User farmer = controller.authenticateFarmer("F001");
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

    private static void verifyFarmerModelInvariants() {
        Farmer farmer = new Farmer(" F001 ", " Sita Rai ", " 9812345601 ",
                " Ilam Bazaar ", "2024-02-29");
        check("F001".equals(farmer.getFarmerId()) && "Sita Rai".equals(farmer.getFullName())
                        && "9812345601".equals(farmer.getPhone())
                        && "Ilam Bazaar".equals(farmer.getVillageWard()),
                "farmer construction trims text fields");
        check("2024-02-29".equals(farmer.getJoinedDate()), "valid leap-year farmer date is accepted");

        String[] invalidRequiredText = {null, "", "  "};
        for (String invalid : invalidRequiredText) {
            expectIllegalArgumentException("invalid farmer ID construction",
                    () -> new Farmer(invalid, "Name", "9812345601", "Village", "2024-01-01"));
            expectIllegalArgumentException("invalid farmer name construction",
                    () -> new Farmer("F001", invalid, "9812345601", "Village", "2024-01-01"));
            expectIllegalArgumentException("invalid farmer village construction",
                    () -> new Farmer("F001", "Name", "9812345601", invalid, "2024-01-01"));
        }
        String[] invalidPhones = {null, "", "123456789", "12345678901", "12345abcde", "123-456-789"};
        for (String invalid : invalidPhones) {
            expectIllegalArgumentException("invalid farmer phone construction",
                    () -> new Farmer("F001", "Name", invalid, "Village", "2024-01-01"));
        }
        String[] invalidDates = {null, "", "2024-2-29", "2023-02-29", "2024-02-30", " 2024-02-29"};
        for (String invalid : invalidDates) {
            expectIllegalArgumentException("invalid farmer date construction",
                    () -> new Farmer("F001", "Name", "9812345601", "Village", invalid));
        }

        expectIllegalArgumentException("invalid farmer ID setter", () -> farmer.setFarmerId(" "));
        check("F001".equals(farmer.getFarmerId()), "invalid farmer ID setter preserves its value");
        expectIllegalArgumentException("invalid farmer name setter", () -> farmer.setFullName(null));
        check("Sita Rai".equals(farmer.getFullName()), "invalid farmer name setter preserves its value");
        expectIllegalArgumentException("invalid farmer phone setter", () -> farmer.setPhone("123"));
        check("9812345601".equals(farmer.getPhone()), "invalid farmer phone setter preserves its value");
        expectIllegalArgumentException("invalid farmer village setter", () -> farmer.setVillageWard(" "));
        check("Ilam Bazaar".equals(farmer.getVillageWard()), "invalid farmer village setter preserves its value");
        expectIllegalArgumentException("invalid farmer date setter", () -> farmer.setJoinedDate("2024-02-30"));
        check("2024-02-29".equals(farmer.getJoinedDate()), "invalid farmer date setter preserves its value");
        farmer.setFullName(" Updated Name ");
        check("Updated Name".equals(farmer.getFullName()), "farmer setter trims text values");
    }

    private static void verifyTeaGradeModelInvariants() {
        TeaGrade grade = new TeaGrade(" Premium ", 90);
        check("Premium".equals(grade.getGradeName()) && grade.getRatePerKg() == 90,
                "valid tea grade construction trims its name");
        expectIllegalArgumentException("null grade name construction", () -> new TeaGrade(null, 90));
        expectIllegalArgumentException("blank grade name construction", () -> new TeaGrade(" ", 90));

        double[] invalidRates = {0, -1, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY};
        for (double invalidRate : invalidRates) {
            expectIllegalArgumentException("invalid tea grade rate construction",
                    () -> new TeaGrade("Premium", invalidRate));
            expectIllegalArgumentException("invalid tea grade rate setter", () -> grade.setRatePerKg(invalidRate));
            check(grade.getRatePerKg() == 90, "invalid tea grade rate setter preserves its value");
        }
        expectIllegalArgumentException("null grade name setter", () -> grade.setGradeName(null));
        check("Premium".equals(grade.getGradeName()), "null tea grade name setter preserves its value");
        expectIllegalArgumentException("blank grade name setter", () -> grade.setGradeName(" \t "));
        check("Premium".equals(grade.getGradeName()), "invalid tea grade name setter preserves its value");
        grade.setRatePerKg(120);
        check(grade.getRatePerKg() == 120, "valid tea grade rate setter updates the rate");
    }

    private static void verifyPaymentModelInvariants() {
        Payment payment = new Payment(" P001 ", " F001 ", 125, "2024-02-29", " Cash ");
        check("P001".equals(payment.getPaymentId()) && "F001".equals(payment.getFarmerId())
                        && payment.getTotalAmount() == 125 && "2024-02-29".equals(payment.getDate())
                        && "Cash".equals(payment.getMethod()),
                "valid payment construction trims text fields");

        String[] invalidRequiredText = {null, "", "  "};
        for (String invalid : invalidRequiredText) {
            expectIllegalArgumentException("invalid payment ID construction",
                    () -> new Payment(invalid, "F001", 125, "2024-01-01", "Cash"));
            expectIllegalArgumentException("invalid payment farmer ID construction",
                    () -> new Payment("P001", invalid, 125, "2024-01-01", "Cash"));
        }
        double[] invalidAmounts = {0, -1, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY};
        for (double invalidAmount : invalidAmounts) {
            expectIllegalArgumentException("invalid payment amount construction",
                    () -> new Payment("P001", "F001", invalidAmount, "2024-01-01", "Cash"));
        }
        String[] invalidDates = {null, "", "2024-2-29", "2023-02-29", "2024-02-30", " 2024-02-29"};
        for (String invalid : invalidDates) {
            expectIllegalArgumentException("invalid payment date construction",
                    () -> new Payment("P001", "F001", 125, invalid, "Cash"));
        }
        String[] invalidMethods = {null, "", " ", "Cheque", "cash"};
        for (String invalid : invalidMethods) {
            expectIllegalArgumentException("invalid payment method construction",
                    () -> new Payment("P001", "F001", 125, "2024-01-01", invalid));
        }

        expectIllegalArgumentException("invalid payment ID setter", () -> payment.setPaymentId(" "));
        check("P001".equals(payment.getPaymentId()), "invalid payment ID setter preserves its value");
        expectIllegalArgumentException("invalid payment farmer ID setter", () -> payment.setFarmerId(null));
        check("F001".equals(payment.getFarmerId()), "invalid payment farmer ID setter preserves its value");
        for (double invalidAmount : invalidAmounts) {
            expectIllegalArgumentException("invalid payment amount setter", () -> payment.setTotalAmount(invalidAmount));
            check(payment.getTotalAmount() == 125, "invalid payment amount setter preserves its value");
        }
        expectIllegalArgumentException("invalid payment date setter", () -> payment.setDate("2024-02-30"));
        check("2024-02-29".equals(payment.getDate()), "invalid payment date setter preserves its value");
        expectIllegalArgumentException("invalid payment method setter", () -> payment.setMethod("Cheque"));
        check("Cash".equals(payment.getMethod()), "invalid payment method setter preserves its value");
        payment.setMethod(" Bank Transfer ");
        check("Bank Transfer".equals(payment.getMethod()), "valid payment method setter trims its value");
    }

    private static void verifyFarmerIdentityRenameAndDeletion() {
        DataStore store = new DataStore();
        store.setGrade(0, new TeaGrade("Premium", 90));
        LedgerController controller = new LedgerController(store);
        User admin = controller.authenticateAdmin("admin", "admin123");
        check(admin != null, "rename test administrator login");

        store.addFarmer(new Farmer("F021", "Rename Farmer", "9812345621", "Ilam", "2026-01-01"));
        controller.addFarmer("F001", "Existing Farmer", "9812345601", "Ilam", "2026-01-01");

        CollectionRecord originalCollection = controller.addCollection(
                "F021", "Premium", 2.5, "2026-02-01");
        Payment originalPayment = controller.payFarmer("F021", "Bank Transfer");
        expectIllegalArgumentException("duplicate farmer ID rename", () ->
                controller.updateFarmer("F021", "F001", "Rename Farmer", "9812345621",
                        "Ilam", "2026-01-01"));
        expectIllegalArgumentException("reserved administrator ID rename", () ->
                controller.updateFarmer("F021", "admin", "Rename Farmer", "9812345621",
                        "Ilam", "2026-01-01"));
        check(!store.updateFarmer("F021", new Farmer("ADMIN", "Rename Farmer", "9812345621",
                        "Ilam", "2026-01-01")),
                "DataStore rejects reserved administrator ID rename by case");
        check("F021".equals(store.findFarmer("F021").getFarmerId()),
                "invalid renames leave the farmer ID unchanged");
        check("F021".equals(store.getCollectionRecords().get(0).getFarmerId())
                        && "F021".equals(store.getPayments().get(0).getFarmerId()),
                "invalid renames leave collection and payment references unchanged");

        controller.updateFarmer("F021", "F020", "Rename Farmer", "9812345621",
                "Ilam", "2026-01-01");
        check(store.findFarmer("F021") == null && "F020".equals(store.findFarmer("F020").getFarmerId()),
                "farmer ID rename replaces the old ID");
        CollectionRecord renamedCollection = store.getCollectionRecords().get(0);
        check(renamedCollection.getRecordId().equals(originalCollection.getRecordId())
                        && "F020".equals(renamedCollection.getFarmerId()),
                "farmer ID rename updates collection references without losing records");
        Payment renamedPayment = controller.getPayments().get(0);
        check("F020".equals(renamedPayment.getFarmerId()),
                "farmer ID rename updates payment references");
        check(renamedPayment.getPaymentId().equals(originalPayment.getPaymentId()),
                "payment ID remains unchanged after farmer rename");
        checkClose(renamedPayment.getTotalAmount(), originalPayment.getTotalAmount(),
                "payment amount remains unchanged after farmer rename");
        check(renamedPayment.getDate().equals(originalPayment.getDate()),
                "payment date remains unchanged after farmer rename");
        check(renamedPayment.getMethod().equals(originalPayment.getMethod()),
                "payment method remains unchanged after farmer rename");
        check(controller.isAuthenticated(admin), "renaming a farmer preserves the administrator session");
        for (int i = 1; i < store.getFarmers().size(); i++) {
            check(store.getFarmers().get(i - 1).getFarmerId()
                            .compareToIgnoreCase(store.getFarmers().get(i).getFarmerId()) <= 0,
                    "farmer storage remains sorted after rename");
        }

        check(!store.removeFarmer("F020"), "DataStore refuses deletion with collection or payment history");
        check(store.findFarmer("F020") != null,
                "DataStore blocked deletion leaves farmer intact");
        expectIllegalArgumentExceptionMessage("collection records",
                () -> controller.deleteFarmer("F020"));
        check(store.findFarmer("F020") != null && store.getCollectionRecords().size() == 1
                        && store.getPayments().size() == 1,
                "controller blocked deletion preserves farmer and financial history");

        controller.addFarmer("F022", "Payment History Farmer", "9812345622", "Ilam", "2026-01-01");
        Payment paymentOnlyHistory = new Payment("P900", "F022", 125, "2026-02-02", "Cash");
        store.addPayment(paymentOnlyHistory);
        check(!store.removeFarmer("F022"), "DataStore refuses deletion with payment history");
        expectIllegalArgumentExceptionMessage("payment records",
                () -> controller.deleteFarmer("F022"));
        check(store.findFarmer("F022") != null
                        && store.getPayments().stream().anyMatch(storedPayment ->
                                storedPayment.getPaymentId().equals(paymentOnlyHistory.getPaymentId())
                                        && storedPayment.getFarmerId().equals(paymentOnlyHistory.getFarmerId())
                                        && storedPayment.getTotalAmount() == paymentOnlyHistory.getTotalAmount()),
                "payment-history deletion block preserves farmer and payment");

        controller.addFarmer("F023", "Safe Delete Farmer", "9812345623", "Ilam", "2026-01-01");
        controller.deleteFarmer("F023");
        check(store.findFarmer("F023") == null, "farmer without financial history can be deleted");
    }

    private static void verifyAuthenticationAndSessions() {
        DataStore store = new DataStore();
        SeedData.load(store);
        LedgerController controller = new LedgerController(store);

        check(controller.authenticateAdmin(null, "admin123") == null, "null admin username rejected");
        check(controller.authenticateAdmin("", "admin123") == null, "empty admin username rejected");
        check(controller.authenticateAdmin(" ", "admin123") == null, "blank admin username rejected");
        check(controller.authenticateAdmin("admin", null) == null, "null admin password rejected");
        check(controller.authenticateAdmin("admin", "") == null, "empty admin password rejected");
        check(controller.authenticateAdmin("wrong", "admin123") == null,
                "incorrect admin username rejected");
        check(controller.authenticateAdmin("admin", "wrong") == null,
                "incorrect admin password rejected");
        check(controller.authenticateAdmin("admin", " admin123 ") == null,
                "admin password must match the demo constant exactly");

        User admin = controller.authenticateAdmin(" admin ", "admin123");
        check(admin != null && admin.getRole() == User.Role.ADMIN
                        && "admin".equals(admin.getUsername()) && admin.getLinkedFarmerId() == null,
                "correct admin login creates an administrator session");
        check(controller.isAuthenticated(admin), "active admin session is authenticated");
        User sameIdentityDifferentObject = new User("admin", User.Role.ADMIN, null);
        check(!controller.isAuthenticated(sameIdentityDifferentObject),
                "isAuthenticated requires the active session object itself");
        check(!controller.isAuthenticated(null), "null session is not authenticated");

        check(controller.authenticateFarmer(null) == null, "null farmer ID rejected");
        check(controller.authenticateFarmer("") == null, "empty farmer ID rejected");
        check(controller.authenticateFarmer("   ") == null, "blank farmer ID rejected");
        check(controller.authenticateFarmer("F999") == null, "unknown farmer ID rejected");
        check(!controller.isAuthenticated(admin), "failed farmer login clears previous admin session");

        User farmer = controller.authenticateFarmer(" f001 ");
        check(farmer != null && farmer.getRole() == User.Role.FARMER
                        && "F001".equals(farmer.getUsername())
                        && "F001".equals(farmer.getLinkedFarmerId()),
                "farmer login trims input and uses the canonical stored ID");
        check(controller.isAuthenticated(farmer), "valid farmer ID logs in without a password");
        check(controller.getFarmer("F001") != null, "logged-in farmer can read own profile");

        User secondFarmer = controller.authenticateFarmer("F002");
        check(secondFarmer != null && controller.isAuthenticated(secondFarmer)
                        && !controller.isAuthenticated(farmer),
                "new farmer login replaces and isolates the previous session");

        User newAdmin = controller.authenticateAdmin("admin", "admin123");
        check(newAdmin != null && controller.isAuthenticated(newAdmin)
                        && !controller.isAuthenticated(secondFarmer),
                "admin login replaces farmer session");
        check(newAdmin != admin, "each login creates a fresh active session object");

        controller.logout();
        check(!controller.isAuthenticated(newAdmin), "logout clears active session");
        expectSecurityException("admin read after logout", controller::getFarmers);
        expectSecurityException("farmer read after logout", () -> controller.getFarmer("F001"));

        check(controller.authenticateAdmin("admin", "admin123") != null,
                "admin can sign in again after logout");
        check(controller.authenticateFarmer("F001") != null,
                "farmer can sign in again after logout");
        expectSecurityException("farmer cannot list farmers", controller::getFarmers);
        expectSecurityException("farmer cannot update grades",
                () -> controller.updateGradeRate("Premium", 100));
        expectSecurityException("farmer cannot manage collections",
                () -> controller.addCollection("F001", "Premium", 1, "2026-01-01"));
        expectSecurityException("farmer cannot manage payments",
                () -> controller.payFarmer("F001", "Cash"));
        expectSecurityException("farmer cannot manage farmers",
                () -> controller.addFarmer("F050", "Forbidden", "9812345650", "Ilam", "2026-01-01"));
        controller.logout();
    }

    private static void verifyFarmerLoginLifecycle() {
        DataStore store = new DataStore();
        store.setGrade(0, new TeaGrade("Premium", 90));
        LedgerController controller = new LedgerController(store);
        check(controller.authenticateAdmin("admin", "admin123") != null,
                "lifecycle test administrator login");

        expectIllegalArgumentException("administrator ID is reserved for new farmers",
                () -> controller.addFarmer("admin", "Reserved Farmer", "9812345601",
                        "Ilam", "2026-01-01"));
        expectIllegalArgumentException("administrator ID is reserved case-insensitively",
                () -> store.addFarmer(new Farmer(" ADMIN ", "Reserved Farmer", "9812345601",
                        "Ilam", "2026-01-01")));
        check(store.findFarmer("admin") == null, "reserved administrator ID is not stored as a farmer");

        controller.addFarmer("F030", "New Farmer", "9812345630", "Ilam", "2026-01-01");
        controller.logout();
        User addedFarmer = controller.authenticateFarmer("f030");
        check(addedFarmer != null && "F030".equals(addedFarmer.getUsername())
                        && "F030".equals(addedFarmer.getLinkedFarmerId()),
                "newly added farmer can log in immediately with a normalized ID");
        controller.logout();
        check(controller.authenticateFarmer("F030") != null,
                "newly added farmer can log in with the canonical ID");

        controller.logout();
        check(controller.authenticateAdmin("admin", "admin123") != null,
                "administrator signs in to rename the farmer");
        controller.updateFarmer("F030", "F031", "Renamed Farmer", "9812345631",
                "Ilam", "2026-01-02");
        controller.logout();
        check(controller.authenticateFarmer("F030") == null,
                "old farmer ID fails after rename");
        User renamedFarmer = controller.authenticateFarmer("f031");
        check(renamedFarmer != null && "F031".equals(renamedFarmer.getUsername())
                        && "F031".equals(renamedFarmer.getLinkedFarmerId()),
                "new farmer ID works after rename");

        controller.logout();
        check(controller.authenticateAdmin("admin", "admin123") != null,
                "administrator signs in to delete the farmer");
        controller.deleteFarmer("F031");
        controller.logout();
        check(controller.authenticateFarmer("F031") == null,
                "deleted farmer cannot log in");
    }

    private static void verifyCollectionRecordInvariants(DataStore seededStore) {
        CollectionRecord record = new CollectionRecord(
                "C900", "F001", "Premium", 2.5, 90, "2026-02-28", false);
        check("C900".equals(record.getRecordId()), "valid record ID is accepted");
        checkClose(record.getAmount(), 225, "amount is calculated from weight and rate");
        check("2026-02-28".equals(record.getDate()), "valid ISO date is accepted");

        expectIllegalArgumentException("null record ID",
                () -> new CollectionRecord(null, "F001", "Premium", 2, 90, "2026-02-28", false));
        expectIllegalArgumentException("blank record ID",
                () -> new CollectionRecord("  ", "F001", "Premium", 2, 90, "2026-02-28", false));
        expectIllegalArgumentException("null farmer ID",
                () -> new CollectionRecord("C900", null, "Premium", 2, 90, "2026-02-28", false));
        expectIllegalArgumentException("blank farmer ID",
                () -> new CollectionRecord("C900", " ", "Premium", 2, 90, "2026-02-28", false));
        expectIllegalArgumentException("null grade name",
                () -> new CollectionRecord("C900", "F001", null, 2, 90, "2026-02-28", false));
        expectIllegalArgumentException("blank grade name",
                () -> new CollectionRecord("C900", "F001", "\t", 2, 90, "2026-02-28", false));

        double[] invalidWeights = {0, -1, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY};
        for (double invalidWeight : invalidWeights) {
            expectIllegalArgumentException("invalid construction weight",
                    () -> new CollectionRecord("C900", "F001", "Premium",
                            invalidWeight, 90, "2026-02-28", false));
        }
        double[] invalidRates = {0, -1, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY};
        for (double invalidRate : invalidRates) {
            expectIllegalArgumentException("invalid construction rate",
                    () -> new CollectionRecord("C900", "F001", "Premium",
                            2, invalidRate, "2026-02-28", false));
        }
        expectIllegalArgumentException("overflowing construction amount",
                () -> new CollectionRecord("C900", "F001", "Premium",
                        Double.MAX_VALUE, 2, "2026-02-28", false));
        expectIllegalArgumentException("underflowing construction amount",
                () -> new CollectionRecord("C900", "F001", "Premium",
                        Double.MIN_VALUE, 0.5, "2026-02-28", false));
        String[] invalidDates = {null, "", "2026-2-28", "2026-02-30", " 2026-02-28"};
        for (String invalidDate : invalidDates) {
            expectIllegalArgumentException("invalid construction date",
                    () -> new CollectionRecord("C900", "F001", "Premium", 2, 90, invalidDate, false));
        }

        record.setWeightKg(3);
        checkClose(record.getAmount(), 270, "amount recalculates after changing weight");
        record.setRateAtTime(100);
        checkClose(record.getAmount(), 300, "amount recalculates after changing recorded rate");
        expectIllegalArgumentException("overflowing weight setter",
                () -> record.setWeightKg(Double.MAX_VALUE));
        check(record.getWeightKg() == 3 && record.getAmount() == 300,
                "overflowing weight setter preserves previous state");
        expectIllegalArgumentException("overflowing rate setter",
                () -> record.setRateAtTime(Double.MAX_VALUE));
        check(record.getRateAtTime() == 100 && record.getAmount() == 300,
                "overflowing rate setter preserves previous state");
        for (double invalidWeight : invalidWeights) {
            expectIllegalArgumentException("invalid weight setter",
                    () -> record.setWeightKg(invalidWeight));
            checkClose(record.getWeightKg(), 3, "invalid weight setter preserves previous weight");
            checkClose(record.getAmount(), 300, "invalid weight setter preserves amount");
        }
        for (double invalidRate : invalidRates) {
            expectIllegalArgumentException("invalid rate setter",
                    () -> record.setRateAtTime(invalidRate));
            checkClose(record.getRateAtTime(), 100, "invalid rate setter preserves previous rate");
            checkClose(record.getAmount(), 300, "invalid rate setter preserves amount");
        }
        CollectionRecord minimumAmountRecord = new CollectionRecord(
                "C902", "F001", "Premium", Double.MIN_VALUE, 1, "2026-02-28", false);
        expectIllegalArgumentException("underflowing rate setter",
                () -> minimumAmountRecord.setRateAtTime(0.5));
        check(minimumAmountRecord.getRateAtTime() == 1
                        && minimumAmountRecord.getAmount() == Double.MIN_VALUE,
                "underflowing rate setter preserves previous state");
        CollectionRecord minimumRateRecord = new CollectionRecord(
                "C903", "F001", "Premium", 1, Double.MIN_VALUE, "2026-02-28", false);
        expectIllegalArgumentException("underflowing weight setter",
                () -> minimumRateRecord.setWeightKg(0.5));
        check(minimumRateRecord.getWeightKg() == 1
                        && minimumRateRecord.getAmount() == Double.MIN_VALUE,
                "underflowing weight setter preserves previous state");
        expectIllegalArgumentException("invalid farmer ID setter", () -> record.setFarmerId(" "));
        check("F001".equals(record.getFarmerId()), "invalid farmer ID setter preserves previous value");
        expectIllegalArgumentException("invalid grade name setter", () -> record.setGradeName(null));
        check("Premium".equals(record.getGradeName()), "invalid grade setter preserves previous value");
        expectIllegalArgumentException("invalid date setter", () -> record.setDate("2026-02-30"));
        check("2026-02-28".equals(record.getDate()), "invalid date setter preserves previous value");
        record.setDate("2024-02-29");
        check("2024-02-29".equals(record.getDate()), "valid leap date setter is accepted");

        TeaGrade currentGrade = new TeaGrade("Premium", 90);
        CollectionRecord historicalRecord = new CollectionRecord(
                "C901", "F001", currentGrade.getGradeName(), 2, currentGrade.getRatePerKg(),
                "2026-02-28", false);
        currentGrade.setRatePerKg(120);
        checkClose(historicalRecord.getRateAtTime(), 90, "record preserves its historical rate");
        checkClose(historicalRecord.getAmount(), 180, "historical rate determines record amount");

        check(seededStore.getCollectionRecords().size() == 56, "seeded collection records remain available");
        for (CollectionRecord seededRecord : seededStore.getCollectionRecords()) {
            checkClose(seededRecord.getAmount(),
                    seededRecord.getWeightKg() * seededRecord.getRateAtTime(),
                    "seeded record amount matches its recorded weight and rate");
        }
    }

    private static void verifyDataStoreDefensiveCopies() {
        DataStore store = new DataStore();
        Farmer submittedFarmer = new Farmer("F100", "Submitted Farmer", "9812345600",
                "Ilam", "2026-01-01");
        TeaGrade submittedGrade = new TeaGrade("Premium", 90);
        CollectionRecord submittedRecord = new CollectionRecord(
                "C100", "F100", "Premium", 2, 90, "2026-01-02", false);
        Payment submittedPayment = new Payment("P100", "F100", 180, "2026-01-03", "Cash");
        store.addFarmer(submittedFarmer);
        store.setGrade(0, submittedGrade);
        store.addCollectionRecord(submittedRecord);
        store.addPayment(submittedPayment);

        Farmer returnedFarmer = store.getFarmers().get(0);
        returnedFarmer.setFullName("Changed copy");
        check("Submitted Farmer".equals(store.findFarmer("F100").getFullName()),
                "farmer getter returns independent objects");
        Farmer foundFarmer = store.findFarmer("F100");
        foundFarmer.setFullName("Changed find result");
        check("Submitted Farmer".equals(store.findFarmer("F100").getFullName()),
                "findFarmer returns an independent object");

        TeaGrade returnedGrade = store.getGrades()[0];
        returnedGrade.setRatePerKg(1);
        check(store.getGrades()[0].getRatePerKg() == 90, "grade getter returns independent objects");

        CollectionRecord returnedRecord = store.getCollectionRecords().get(0);
        returnedRecord.setWeightKg(9);
        returnedRecord.setRateAtTime(99);
        returnedRecord.setFarmerId("F999");
        returnedRecord.setPaid(true);
        CollectionRecord storedRecord = store.getCollectionRecords().get(0);
        check(storedRecord.getWeightKg() == 2 && storedRecord.getRateAtTime() == 90
                        && "F100".equals(storedRecord.getFarmerId()) && !storedRecord.isPaid(),
                "collection getter returns independent objects");

        Queue<CollectionRecord> returnedRecent = store.getRecentCollectionRecords();
        returnedRecent.peek().setWeightKg(8);
        returnedRecent.clear();
        check(store.getRecentCollectionRecords().size() == 1
                        && store.getRecentCollectionRecords().peek().getWeightKg() == 2
                        && store.getCollectionRecords().get(0).getWeightKg() == 2,
                "recent queue structure and records are independent copies");

        Payment returnedPayment = store.getPayments().get(0);
        returnedPayment.setPaymentId("P999");
        returnedPayment.setFarmerId("F999");
        returnedPayment.setTotalAmount(1);
        returnedPayment.setDate("2026-01-04");
        returnedPayment.setMethod("eSewa");
        Payment storedPayment = store.getPayments().get(0);
        check("P100".equals(storedPayment.getPaymentId()) && "F100".equals(storedPayment.getFarmerId())
                        && storedPayment.getTotalAmount() == 180 && "2026-01-03".equals(storedPayment.getDate())
                        && "Cash".equals(storedPayment.getMethod()),
                "payment getter returns independent objects");

        submittedFarmer.setFullName("Changed submitted object");
        submittedGrade.setRatePerKg(2);
        submittedRecord.setWeightKg(7);
        submittedRecord.setFarmerId("F998");
        submittedPayment.setTotalAmount(2);
        submittedPayment.setMethod("Bank Transfer");
        check("Submitted Farmer".equals(store.findFarmer("F100").getFullName())
                        && store.getGrades()[0].getRatePerKg() == 90
                        && store.getCollectionRecords().get(0).getWeightKg() == 2
                        && "F100".equals(store.getCollectionRecords().get(0).getFarmerId())
                        && store.getPayments().get(0).getTotalAmount() == 180
                        && "Cash".equals(store.getPayments().get(0).getMethod()),
                "DataStore copies mutable objects when they are inserted");
    }

    private static void verifyDataStoreIntegrity() {
        DataStore store = new DataStore();
        Farmer firstFarmer = new Farmer("F301", "First Farmer", "9812345601", "Ilam", "2026-01-01");
        Farmer secondFarmer = new Farmer("F302", "Second Farmer", "9812345602", "Ilam", "2026-01-01");
        store.addFarmer(firstFarmer);
        store.addFarmer(secondFarmer);
        store.setGrade(0, new TeaGrade("Premium", 90));
        store.setGrade(1, new TeaGrade("Grade A", 75));

        expectIllegalArgumentException("DataStore rejects a duplicate farmer ID",
                () -> store.addFarmer(new Farmer("F301", "Duplicate", "9812345603",
                        "Ilam", "2026-01-02")));
        expectIllegalArgumentException("DataStore rejects a farmer ID duplicate with different case",
                () -> store.addFarmer(new Farmer("f301", "Duplicate", "9812345603",
                        "Ilam", "2026-01-02")));
        expectIllegalArgumentException("DataStore rejects the reserved administrator farmer ID",
                () -> store.addFarmer(new Farmer("admin", "Reserved", "9812345604",
                        "Ilam", "2026-01-02")));
        expectIllegalArgumentException("DataStore rejects the reserved administrator ID by case",
                () -> store.addFarmer(new Farmer("ADMIN", "Reserved", "9812345604",
                        "Ilam", "2026-01-02")));
        Farmer attemptedDuplicate = new Farmer("F302", "Changed Second Farmer", "9812345605",
                "Changed Village", "2026-01-03");
        check(!store.updateFarmer("F301", attemptedDuplicate),
                "DataStore rejects renaming a farmer to another existing ID");
        Farmer attemptedReserved = new Farmer("admin", "Changed First Farmer", "9812345606",
                "Changed Village", "2026-01-03");
        check(!store.updateFarmer("F301", attemptedReserved),
                "DataStore rejects renaming a farmer to the reserved administrator ID");
        check(store.getFarmers().size() == 2
                        && "First Farmer".equals(store.findFarmer("F301").getFullName())
                        && "Second Farmer".equals(store.findFarmer("F302").getFullName()),
                "failed farmer insertions and renames preserve original farmer data");

        expectIllegalArgumentException("DataStore rejects duplicate grade names",
                () -> store.setGrade(2, new TeaGrade("Premium", 100)));
        expectIllegalArgumentException("DataStore rejects grade names duplicated with different case",
                () -> store.setGrade(2, new TeaGrade("gRaDe A", 100)));
        expectIllegalArgumentException("DataStore rejects a negative grade slot",
                () -> store.setGrade(-1, new TeaGrade("New Grade", 100)));
        expectIllegalArgumentException("DataStore rejects a grade slot beyond the four-grade array",
                () -> store.setGrade(4, new TeaGrade("New Grade", 100)));
        double[] invalidGradeRates = {0, -1, Double.NaN, Double.POSITIVE_INFINITY};
        for (double rate : invalidGradeRates) {
            expectIllegalArgumentException("DataStore rejects an invalid grade rate",
                    () -> store.updateGradeRate("Premium", rate));
        }
        check(store.updateGradeRate("pReMiUm", 100)
                        && store.getGrades()[0].getRatePerKg() == 100
                        && store.getGrades().length == 4
                        && new LedgerController(store).getRate("pReMiUm") == 100,
                "grade lookup and rate updates are case-insensitive and retain four slots");

        CollectionRecord historicalRecord = new CollectionRecord(
                "C301", "F301", "Premium", 2, 90, "2026-01-04", false);
        store.addCollectionRecord(historicalRecord);
        expectIllegalArgumentException("DataStore protects grade references used by records",
                () -> store.setGrade(0, new TeaGrade("New Premium", 110)));
        expectIllegalArgumentException("DataStore protects grade references from clearing",
                () -> store.setGrade(0, null));
        check("Premium".equals(store.getGrades()[0].getGradeName())
                        && store.getCollectionRecords().get(0).getRateAtTime() == 90
                        && store.getCollectionRecords().get(0).getAmount() == 180,
                "rejected grade replacement preserves grade and historical collection rates");

        ArrayList<CollectionRecord> recordsBeforeFailures = new ArrayList<>(store.getCollectionRecords());
        Queue<CollectionRecord> queueBeforeFailures = store.getRecentCollectionRecords();
        expectIllegalArgumentException("DataStore rejects collection for a missing farmer",
                () -> store.addCollectionRecord(new CollectionRecord(
                        "C302", "F999", "Premium", 1, 90, "2026-01-05", false)));
        checkCollectionStateUnchanged(store, recordsBeforeFailures, queueBeforeFailures,
                "missing-farmer collection rejection is atomic");
        expectIllegalArgumentException("DataStore rejects collection for a missing grade",
                () -> store.addCollectionRecord(new CollectionRecord(
                        "C302", "F301", "Unknown", 1, 90, "2026-01-05", false)));
        checkCollectionStateUnchanged(store, recordsBeforeFailures, queueBeforeFailures,
                "missing-grade collection rejection is atomic");
        expectIllegalArgumentException("DataStore rejects duplicate collection IDs",
                () -> store.addCollectionRecord(new CollectionRecord(
                        "C301", "F301", "Premium", 1, 90, "2026-01-05", false)));
        expectIllegalArgumentException("DataStore rejects collection IDs duplicated with different case",
                () -> store.addCollectionRecord(new CollectionRecord(
                        "c301", "F301", "Premium", 1, 90, "2026-01-05", false)));
        checkCollectionStateUnchanged(store, recordsBeforeFailures, queueBeforeFailures,
                "duplicate collection rejection is atomic");

        CollectionRecord invalidFarmerUpdate = new CollectionRecord(
                "C301", "F999", "Premium", 3, 100, "2026-01-06", false);
        expectIllegalArgumentException("DataStore rejects collection update for a missing farmer",
                () -> store.updateUnpaidCollectionRecord(invalidFarmerUpdate));
        checkCollectionStateUnchanged(store, recordsBeforeFailures, queueBeforeFailures,
                "missing-farmer collection update rejection is atomic");
        CollectionRecord invalidGradeUpdate = new CollectionRecord(
                "C301", "F301", "Unknown", 3, 100, "2026-01-06", false);
        expectIllegalArgumentException("DataStore rejects collection update for a missing grade",
                () -> store.updateUnpaidCollectionRecord(invalidGradeUpdate));
        checkCollectionStateUnchanged(store, recordsBeforeFailures, queueBeforeFailures,
                "missing-grade collection update rejection is atomic");
        expectIllegalArgumentException("DataStore rejects duplicate collection IDs with case differences",
                () -> store.addCollectionRecord(new CollectionRecord(
                        "c301", "F301", "Premium", 1, 90, "2026-01-05", false)));

        expectIllegalArgumentException("DataStore rejects payment for a missing farmer",
                () -> store.addPayment(new Payment("P301", "F999", 100, "2026-01-07", "Cash")));
        Payment payment = new Payment("P301", "F301", 180, "2026-01-07", "Cash");
        store.addPayment(payment);
        expectIllegalArgumentException("DataStore rejects duplicate payment IDs",
                () -> store.addPayment(new Payment("P301", "F302", 100, "2026-01-08", "Cash")));
        expectIllegalArgumentException("DataStore rejects payment IDs duplicated with different case",
                () -> store.addPayment(new Payment("p301", "F302", 100, "2026-01-08", "Cash")));
        check(store.getPayments().size() == 1
                        && store.getPayments().get(0).getPaymentId().equals("P301")
                        && store.getPayments().get(0).getFarmerId().equals("F301")
                        && store.nextPaymentNumber() == 2,
                "failed payment additions preserve payment history and valid IDs remain unique");

        expectIllegalArgumentException("DataStore refuses a payment for an unknown farmer",
                () -> store.recordPaymentForFarmer("F999", "P302", "2026-01-08", "Cash"));
        checkCollectionStateUnchanged(store, recordsBeforeFailures, queueBeforeFailures,
                "unknown-farmer payment preserves collection storage and queue");
        checkRecentQueueMatchesTail(store, "direct DataStore integrity checks preserve queue invariants");
    }

    private static void verifyPaymentTransactions() {
        DataStore normalStore = createPaymentStore();
        LedgerController normalController = createAdminController(normalStore);
        normalStore.addCollectionRecord(new CollectionRecord(
                "C401", "F401", "Premium", 2, 10, "2026-01-01", false));
        normalStore.addCollectionRecord(new CollectionRecord(
                "C402", "F401", "Premium", 3, 10, "2026-01-02", false));
        check(normalController.getPendingBalances().get("F401") == 50
                        && normalController.getPendingTotal() == 50
                        && normalController.getFarmerTotals("F401")[2] == 50,
                "normal unpaid records produce finite aggregate totals");
        Queue<CollectionRecord> normalQueue = normalStore.getRecentCollectionRecords();
        Payment successfulPayment = normalController.payFarmer("F401", "Cash");
        check(successfulPayment.getTotalAmount() == 50
                        && normalStore.getPayments().size() == 1
                        && normalStore.getCollectionRecords().stream().allMatch(CollectionRecord::isPaid),
                "successful payment records the complete total and marks unpaid records paid");
        check(sameRecordIds(normalQueue, normalStore.getRecentCollectionRecords()),
                "successful payment does not alter recent-record queue contents");
        successfulPayment.setTotalAmount(1);
        check(normalStore.getPayments().get(0).getTotalAmount() == 50,
                "payment transaction returns an independent payment copy");

        DataStore overflowStore = createPaymentStore();
        LedgerController overflowController = createAdminController(overflowStore);
        overflowStore.addPayment(new Payment("P499", "F401", 5, "2026-01-01", "Cash"));
        String today = LocalDate.now().toString();
        overflowStore.addCollectionRecord(new CollectionRecord(
                "C411", "F401", "Premium", 1, 1.2e308, today, false));
        overflowStore.addCollectionRecord(new CollectionRecord(
                "C412", "F401", "Premium", 1, 1.2e308, today, false));
        ArrayList<CollectionRecord> overflowRecords = new ArrayList<>(overflowStore.getCollectionRecords());
        ArrayList<Payment> overflowPayments = overflowStore.getPayments();
        Queue<CollectionRecord> overflowQueue = overflowStore.getRecentCollectionRecords();
        expectArithmeticException("farmer monetary aggregate overflow",
                () -> overflowController.getFarmerTotals("F401"));
        expectArithmeticException("pending balance overflow",
                overflowController::getPendingBalances);
        expectArithmeticException("pending total overflow",
                overflowController::getPendingTotal);
        expectArithmeticException("today monetary aggregate overflow",
                overflowController::getTodayTotals);
        expectArithmeticException("payment total overflow",
                () -> overflowStore.recordPaymentForFarmer(
                        "F401", "P401", today, "Cash"));
        checkFailedPaymentUnchanged(overflowStore, overflowRecords, overflowPayments, overflowQueue,
                "overflowing payment transaction");

        DataStore totalOverflowStore = createPaymentStore();
        totalOverflowStore.addFarmer(new Farmer("F402", "Second Payment Farmer", "9812345602",
                "Ilam", "2026-01-01"));
        LedgerController totalOverflowController = createAdminController(totalOverflowStore);
        totalOverflowStore.addCollectionRecord(new CollectionRecord(
                "C413", "F401", "Premium", 1, 1.2e308, today, false));
        totalOverflowStore.addCollectionRecord(new CollectionRecord(
                "C414", "F402", "Premium", 1, 1.2e308, today, false));
        check(totalOverflowController.getPendingBalances().size() == 2,
                "per-farmer pending balances remain finite before overall overflow");
        expectArithmeticException("overall pending total overflow",
                totalOverflowController::getPendingTotal);

        DataStore duplicateStore = createPaymentStore();
        LedgerController duplicateController = createAdminController(duplicateStore);
        duplicateStore.addCollectionRecord(new CollectionRecord(
                "C421", "F401", "Premium", 2, 10, "2026-01-01", false));
        duplicateStore.addPayment(new Payment("P421", "F401", 20, "2026-01-02", "Cash"));
        ArrayList<CollectionRecord> duplicateRecords = new ArrayList<>(duplicateStore.getCollectionRecords());
        ArrayList<Payment> duplicatePayments = duplicateStore.getPayments();
        Queue<CollectionRecord> duplicateQueue = duplicateStore.getRecentCollectionRecords();
        expectIllegalArgumentException("duplicate payment ID leaves records unpaid",
                () -> duplicateStore.recordPaymentForFarmer(
                        "F401", "P421", "2026-01-03", "Cash"));
        checkFailedPaymentUnchanged(duplicateStore, duplicateRecords, duplicatePayments, duplicateQueue,
                "duplicate payment ID");

        DataStore invalidMethodStore = createPaymentStore();
        LedgerController invalidMethodController = createAdminController(invalidMethodStore);
        invalidMethodStore.addCollectionRecord(new CollectionRecord(
                "C431", "F401", "Premium", 2, 10, "2026-01-01", false));
        ArrayList<CollectionRecord> invalidMethodRecords =
                new ArrayList<>(invalidMethodStore.getCollectionRecords());
        ArrayList<Payment> invalidMethodPayments = invalidMethodStore.getPayments();
        Queue<CollectionRecord> invalidMethodQueue = invalidMethodStore.getRecentCollectionRecords();
        expectIllegalArgumentException("invalid payment method is rejected",
                () -> invalidMethodController.payFarmer("F401", "Cheque"));
        checkFailedPaymentUnchanged(invalidMethodStore, invalidMethodRecords,
                invalidMethodPayments, invalidMethodQueue, "invalid payment method");

        DataStore noBalanceStore = createPaymentStore();
        LedgerController noBalanceController = createAdminController(noBalanceStore);
        ArrayList<CollectionRecord> noBalanceRecords =
                new ArrayList<>(noBalanceStore.getCollectionRecords());
        ArrayList<Payment> noBalancePayments = noBalanceStore.getPayments();
        Queue<CollectionRecord> noBalanceQueue = noBalanceStore.getRecentCollectionRecords();
        expectIllegalArgumentException("farmer without unpaid records is rejected",
                () -> noBalanceController.payFarmer("F401", "Cash"));
        checkFailedPaymentUnchanged(noBalanceStore, noBalanceRecords,
                noBalancePayments, noBalanceQueue, "farmer without unpaid records");

        DataStore updateStore = createPaymentStore();
        CollectionRecord original = new CollectionRecord(
                "C441", "F401", "Premium", 1e308, 1e-308, "2026-01-01", false);
        updateStore.addCollectionRecord(original);
        CollectionRecord ratioUpdate = new CollectionRecord(
                "C441", "F401", "Premium", 1e-308, 1e308, "2026-01-02", false);
        CollectionRecord updated = updateStore.updateUnpaidCollectionRecord(ratioUpdate);
        check(updated != null && Double.isFinite(updated.getAmount())
                        && updateStore.getCollectionRecords().get(0).getWeightKg() == 1e-308
                        && updateStore.getCollectionRecords().get(0).getRateAtTime() == 1e308,
                "collection updates validate and apply weight-rate pairs atomically");
    }

    private static DataStore createPaymentStore() {
        DataStore store = new DataStore();
        store.setGrade(0, new TeaGrade("Premium", 10));
        store.addFarmer(new Farmer("F401", "Payment Farmer", "9812345601",
                "Ilam", "2026-01-01"));
        return store;
    }

    private static LedgerController createAdminController(DataStore store) {
        LedgerController controller = new LedgerController(store);
        check(controller.authenticateAdmin("admin", "admin123") != null,
                "payment transaction administrator login");
        return controller;
    }

    private static void checkFailedPaymentUnchanged(DataStore store,
                                                    ArrayList<CollectionRecord> expectedRecords,
                                                    ArrayList<Payment> expectedPayments,
                                                    Queue<CollectionRecord> expectedQueue,
                                                    String name) {
        check(sameCollectionRecords(expectedRecords,
                        new ArrayList<>(store.getCollectionRecords())),
                name + " leaves collection records and paid flags unchanged");
        check(samePayments(expectedPayments, store.getPayments()),
                name + " leaves payment history and count unchanged");
        check(sameRecordIds(expectedQueue, store.getRecentCollectionRecords()),
                name + " leaves the recent-record queue unchanged");
    }

    private static boolean samePayments(ArrayList<Payment> first, ArrayList<Payment> second) {
        if (first.size() != second.size()) return false;
        for (int i = 0; i < first.size(); i++) {
            Payment left = first.get(i);
            Payment right = second.get(i);
            if (!left.getPaymentId().equals(right.getPaymentId())
                    || !left.getFarmerId().equals(right.getFarmerId())
                    || left.getTotalAmount() != right.getTotalAmount()
                    || !left.getDate().equals(right.getDate())
                    || !left.getMethod().equals(right.getMethod())) return false;
        }
        return true;
    }

    private static void expectArithmeticException(String name, Runnable operation) {
        try {
            operation.run();
        } catch (ArithmeticException exception) {
            check(exception.getMessage() != null && exception.getMessage().contains("finite"),
                    name + " reports a finite-range failure");
            return;
        }
        throw new IllegalStateException("Failed: " + name);
    }

    private static void checkCollectionStateUnchanged(DataStore store,
                                                       ArrayList<CollectionRecord> expectedRecords,
                                                       Queue<CollectionRecord> expectedQueue,
                                                       String name) {
        ArrayList<CollectionRecord> actualRecords = new ArrayList<>(store.getCollectionRecords());
        check(sameCollectionRecords(expectedRecords, actualRecords), name + " (collection storage)");
        check(sameRecordIds(expectedQueue, store.getRecentCollectionRecords()), name + " (recent queue)");
    }

    private static boolean sameCollectionRecords(ArrayList<CollectionRecord> first,
                                                 ArrayList<CollectionRecord> second) {
        if (first.size() != second.size()) return false;
        for (int i = 0; i < first.size(); i++) {
            CollectionRecord left = first.get(i);
            CollectionRecord right = second.get(i);
            if (!left.getRecordId().equals(right.getRecordId())
                    || !left.getFarmerId().equals(right.getFarmerId())
                    || !left.getGradeName().equals(right.getGradeName())
                    || left.getWeightKg() != right.getWeightKg()
                    || left.getRateAtTime() != right.getRateAtTime()
                    || !left.getDate().equals(right.getDate())
                    || left.isPaid() != right.isPaid()) return false;
        }
        return true;
    }

    private static void verifyControlledMutations() {
        DataStore store = new DataStore();
        store.setGrade(0, new TeaGrade("Premium", 90));
        LedgerController controller = new LedgerController(store);
        check(controller.authenticateAdmin("admin", "admin123") != null,
                "controlled-mutation administrator login");
        controller.addFarmer("F101", "Mutation Farmer", "9812345601", "Ilam", "2026-01-01");

        CollectionRecord historicalRecord = controller.addCollection(
                "F101", "Premium", 2, "2026-01-02");
        controller.updateGradeRate("Premium", 100);
        check(controller.getRate("Premium") == 100
                        && store.getCollectionRecords().get(0).getRateAtTime() == 90,
                "grade-rate updates preserve historical collection rates");
        expectIllegalArgumentException("DataStore rejects an invalid grade rate",
                () -> store.updateGradeRate("Premium", 0));
        check(store.getGrades()[0].getRatePerKg() == 100,
                "invalid grade-rate updates preserve the current rate");

        CollectionRecord editedRecord = controller.addCollection(
                "F101", "Premium", 1, "2026-01-03");
        CollectionRecord updatedRecord = controller.updateCollection(
                editedRecord.getRecordId(), "F101", "Premium", 3, "2026-01-04");
        check(updatedRecord.getWeightKg() == 3 && updatedRecord.getRateAtTime() == 100
                        && updatedRecord.getAmount() == 300
                        && store.getCollectionRecords().get(1).getAmount() == 300,
                "controlled collection updates store weight times its recorded rate");
        check(countRecentRecords(store.getRecentCollectionRecords(), editedRecord.getRecordId()) == 1,
                "controlled collection update keeps the recent queue entry consistent");

        Payment payment = controller.payFarmer("F101", "Cash");
        check(payment.getTotalAmount() == 480
                        && store.getCollectionRecords().stream().allMatch(CollectionRecord::isPaid),
                "payment processing marks all unpaid stored records paid and totals their amounts");
        checkRecentQueueMatchesTail(store, "recent queue remains correct after payment");
        check(store.getPayments().size() == 1
                        && store.getPayments().get(0).getTotalAmount() == payment.getTotalAmount(),
                "payment processing retains independent historical details");

        controller.updateFarmer("F101", "F102", "Renamed Farmer", "9812345602",
                "Ilam", "2026-01-05");
        check(store.findFarmer("F102") != null && store.findFarmer("F101") == null
                        && store.getCollectionRecords().stream()
                                .allMatch(record -> "F102".equals(record.getFarmerId()))
                        && store.getPayments().get(0).getFarmerId().equals("F102")
                        && store.getRecentCollectionRecords().stream()
                                .allMatch(record -> "F102".equals(record.getFarmerId())),
                "farmer renaming updates collection, payment and recent-queue relationships");
        check(store.getPayments().get(0).getPaymentId().equals(payment.getPaymentId())
                        && store.getPayments().get(0).getTotalAmount() == payment.getTotalAmount()
                        && store.getPayments().get(0).getDate().equals(payment.getDate())
                        && store.getPayments().get(0).getMethod().equals(payment.getMethod()),
                "farmer renaming preserves payment history details");
        check(store.getRecentCollectionRecords().size() == 2
                        && historicalRecord.getRateAtTime() == 90,
                "controlled mutations preserve historical rates and recent queue contents");
        checkRecentQueueMatchesTail(store, "recent queue remains correct after farmer rename");
    }

    private static void checkClose(double actual, double expected, String name) {
        if (Math.abs(actual - expected) > 1e-9) {
            throw new IllegalStateException("Failed: " + name);
        }
    }

    private static void verifyRecentQueueStorage() {
        DataStore store = new DataStore();
        SeedData.load(store);
        check(store.getCollectionRecords().size() == 56, "initial collection storage contains 56 records");

        Queue<CollectionRecord> initialQueue = store.getRecentCollectionRecords();
        check(initialQueue.size() == 5, "initial recent queue contains five records");
        String[] seededTail = {"C052", "C053", "C054", "C055", "C056"};
        int index = 0;
        for (CollectionRecord record : initialQueue) {
            check(record.getRecordId().equals(seededTail[index++]), "initial queue contains seeded tail in order");
        }
        check(initialQueue.poll().getRecordId().equals("C052")
                        && store.getRecentCollectionRecords().peek().getRecordId().equals("C052"),
                "queue accessor returns an independent snapshot");
        expectIllegalArgumentException("duplicate collection record ID",
                () -> store.addCollectionRecord(new CollectionRecord(
                        "C056", "F001", "Premium", 2, 90, "2026-01-05", false)));

        store.addCollectionRecord(new CollectionRecord(
                "C057", "F001", "Premium", 2, 90, "2026-01-05", false));
        Queue<CollectionRecord> afterAdd = store.getRecentCollectionRecords();
        check(afterAdd.size() == 5, "recent queue remains capped after adding a record");
        String[] expectedAfterAdd = {"C053", "C054", "C055", "C056", "C057"};
        index = 0;
        for (CollectionRecord record : afterAdd) {
            check(record.getRecordId().equals(expectedAfterAdd[index++]),
                    "new record evicts the oldest and preserves queue order");
        }

        check(store.removeCollectionRecord("C055"), "individual recent record can be removed");
        check(!containsRecord(store.getRecentCollectionRecords(), "C055"),
                "individual removal updates recent queue");
        checkRecentQueueMatchesTail(store, "recent queue matches collection tail after individual deletion");
    }

    private static void verifyRecentQueueDeletionReplenishment() {
        DataStore individualDeletionStore = new DataStore();
        SeedData.load(individualDeletionStore);
        check(individualDeletionStore.removeCollectionRecord("C056"), "delete newest individual record");
        checkRecentQueueMatchesTail(individualDeletionStore, "queue replenishes after deleting C056");
        checkRecordIds(individualDeletionStore.getRecentCollectionRecords(),
                new String[]{"C051", "C052", "C053", "C054", "C055"},
                "deleting C056 replenishes with C051 through C055");

        DataStore olderDeletionStore = new DataStore();
        SeedData.load(olderDeletionStore);
        check(olderDeletionStore.removeCollectionRecord("C029"), "delete unpaid record outside recent queue");
        checkRecentQueueMatchesTail(olderDeletionStore, "queue matches tail after older-record deletion");
        checkRecordIds(olderDeletionStore.getRecentCollectionRecords(),
                new String[]{"C052", "C053", "C054", "C055", "C056"},
                "deleting an older unpaid record leaves the recent records unchanged");

        DataStore smallStore = new DataStore();
        smallStore.addFarmer(new Farmer("F001", "Queue Farmer", "9812345600",
                "Ilam", "2026-01-01"));
        smallStore.setGrade(0, new TeaGrade("Premium", 90));
        for (int i = 1; i <= 4; i++) {
            smallStore.addCollectionRecord(new CollectionRecord(
                    String.format("C%03d", i), "F001", "Premium", 2, 90, "2026-01-05", false));
        }
        checkRecentQueueMatchesTail(smallStore, "queue handles fewer than five records");
        check(smallStore.getRecentCollectionRecords().size() == 4,
                "small collection queue contains fewer than five records");
        for (int i = 1; i <= 4; i++) {
            check(smallStore.removeCollectionRecord(String.format("C%03d", i)),
                    "delete record from small collection");
            checkRecentQueueMatchesTail(smallStore, "queue matches tail after small-collection deletion");
        }
        check(smallStore.getRecentCollectionRecords().isEmpty(),
                "deleting all records leaves an empty recent queue");
    }

    private static void verifyCollectionDeletionProtection() {
        DataStore unpaidStore = new DataStore();
        unpaidStore.setGrade(0, new TeaGrade("Premium", 90));
        LedgerController unpaidController = new LedgerController(unpaidStore);
        check(unpaidController.authenticateAdmin("admin", "admin123") != null,
                "deletion test administrator login");
        unpaidController.addFarmer("F200", "Deletion Farmer", "9812345600", "Ilam", "2026-01-01");
        CollectionRecord unpaidRecord = null;
        for (int i = 1; i <= 6; i++) {
            unpaidRecord = unpaidController.addCollection(
                    "F200", "Premium", i, "2026-01-02");
        }
        check(unpaidRecord != null, "unpaid deletion test record created");
        String unpaidRecordId = unpaidRecord.getRecordId();
        unpaidController.deleteCollection(unpaidRecordId);
        check(unpaidStore.getCollectionRecords().size() == 5
                        && unpaidStore.getCollectionRecords().stream().noneMatch(record ->
                                record.getRecordId().equals(unpaidRecordId)),
                "controller deletes an unpaid collection record");
        checkRecentQueueMatchesTail(unpaidStore, "unpaid deletion replenishes the recent queue");
        checkRecordIds(unpaidStore.getRecentCollectionRecords(),
                new String[]{"C001", "C002", "C003", "C004", "C005"},
                "unpaid deletion leaves the latest remaining records in the queue");

        Queue<CollectionRecord> queueBeforeMissing = unpaidStore.getRecentCollectionRecords();
        int countBeforeMissing = unpaidStore.getCollectionRecords().size();
        expectIllegalArgumentExceptionMessage("not found",
                () -> unpaidController.deleteCollection("C999"));
        check(unpaidStore.getCollectionRecords().size() == countBeforeMissing
                        && sameRecordIds(queueBeforeMissing, unpaidStore.getRecentCollectionRecords()),
                "missing-record deletion preserves collection storage and recent queue");

        DataStore paidControllerStore = new DataStore();
        paidControllerStore.setGrade(0, new TeaGrade("Premium", 90));
        LedgerController paidController = new LedgerController(paidControllerStore);
        check(paidController.authenticateAdmin("admin", "admin123") != null,
                "paid deletion test administrator login");
        paidController.addFarmer("F201", "Paid Farmer", "9812345601", "Ilam", "2026-01-01");
        CollectionRecord paidRecord = paidController.addCollection(
                "F201", "Premium", 2, "2026-01-03");
        Payment payment = paidController.payFarmer("F201", "Cash");
        Queue<CollectionRecord> queueBeforePaidDeletion =
                paidControllerStore.getRecentCollectionRecords();
        int countBeforePaidDeletion = paidControllerStore.getCollectionRecords().size();
        int paymentCountBeforePaidDeletion = paidControllerStore.getPayments().size();
        expectIllegalArgumentExceptionMessage("financial history",
                () -> paidController.deleteCollection(paidRecord.getRecordId()));
        CollectionRecord retainedPaidRecord = paidControllerStore.getCollectionRecords().get(0);
        check(retainedPaidRecord.isPaid()
                        && retainedPaidRecord.getRecordId().equals(paidRecord.getRecordId())
                        && retainedPaidRecord.getFarmerId().equals(paidRecord.getFarmerId())
                        && retainedPaidRecord.getGradeName().equals(paidRecord.getGradeName())
                        && retainedPaidRecord.getWeightKg() == paidRecord.getWeightKg()
                        && retainedPaidRecord.getRateAtTime() == paidRecord.getRateAtTime()
                        && retainedPaidRecord.getDate().equals(paidRecord.getDate()),
                "controller refuses paid deletion and preserves the original record");
        check(paidControllerStore.getCollectionRecords().size() == countBeforePaidDeletion
                        && sameRecordIds(queueBeforePaidDeletion,
                                paidControllerStore.getRecentCollectionRecords()),
                "controller paid-deletion failure preserves collection count and queue");
        check(paidControllerStore.getPayments().size() == paymentCountBeforePaidDeletion
                        && paidControllerStore.getPayments().get(0).getPaymentId().equals(payment.getPaymentId())
                        && paidControllerStore.getPayments().get(0).getTotalAmount() == payment.getTotalAmount()
                        && paidControllerStore.getPayments().get(0).getFarmerId().equals(payment.getFarmerId())
                        && paidControllerStore.getPayments().get(0).getDate().equals(payment.getDate())
                        && paidControllerStore.getPayments().get(0).getMethod().equals(payment.getMethod()),
                "controller paid-deletion failure preserves payment history");

        DataStore directStore = new DataStore();
        directStore.addFarmer(new Farmer("F202", "Direct Paid Farmer", "9812345602",
                "Ilam", "2026-01-01"));
        directStore.setGrade(0, new TeaGrade("Premium", 90));
        CollectionRecord directPaidRecord = new CollectionRecord(
                "C900", "F202", "Premium", 3, 90, "2026-01-04", true);
        Payment directPayment = new Payment("P900", "F202", 270, "2026-01-05", "Bank Transfer");
        directStore.addCollectionRecord(directPaidRecord);
        directStore.addPayment(directPayment);
        Queue<CollectionRecord> directQueueBefore = directStore.getRecentCollectionRecords();
        expectIllegalStateExceptionMessage("financial history",
                () -> directStore.removeCollectionRecord(directPaidRecord.getRecordId()));
        CollectionRecord retainedDirectRecord = directStore.getCollectionRecords().get(0);
        check(retainedDirectRecord.isPaid()
                        && retainedDirectRecord.getRecordId().equals(directPaidRecord.getRecordId())
                        && retainedDirectRecord.getFarmerId().equals(directPaidRecord.getFarmerId())
                        && retainedDirectRecord.getGradeName().equals(directPaidRecord.getGradeName())
                        && retainedDirectRecord.getWeightKg() == directPaidRecord.getWeightKg()
                        && retainedDirectRecord.getRateAtTime() == directPaidRecord.getRateAtTime()
                        && retainedDirectRecord.getDate().equals(directPaidRecord.getDate()),
                "DataStore refuses direct deletion and preserves the paid record");
        check(directStore.getCollectionRecords().size() == 1
                        && sameRecordIds(directQueueBefore, directStore.getRecentCollectionRecords()),
                "DataStore paid-deletion failure preserves collection count and queue");
        check(directStore.getPayments().size() == 1
                        && directStore.getPayments().get(0).getPaymentId().equals(directPayment.getPaymentId())
                        && directStore.getPayments().get(0).getTotalAmount() == directPayment.getTotalAmount()
                        && directStore.getPayments().get(0).getFarmerId().equals(directPayment.getFarmerId())
                        && directStore.getPayments().get(0).getDate().equals(directPayment.getDate())
                        && directStore.getPayments().get(0).getMethod().equals(directPayment.getMethod()),
                "DataStore paid-deletion failure preserves payment history");
    }

    private static void checkRecentQueueMatchesTail(DataStore store, String name) {
        ArrayList<CollectionRecord> collectionRecords = new ArrayList<>(store.getCollectionRecords());
        Queue<CollectionRecord> recentRecords = store.getRecentCollectionRecords();
        int expectedSize = Math.min(5, collectionRecords.size());
        check(recentRecords.size() == expectedSize, name + " (size)");
        int firstRecentIndex = collectionRecords.size() - expectedSize;
        int index = firstRecentIndex;
        for (CollectionRecord recentRecord : recentRecords) {
            check(recentRecord.getRecordId().equals(collectionRecords.get(index++).getRecordId()),
                    name + " (insertion order)");
        }
        check(recentQueueHasUniqueIds(recentRecords), name + " (no duplicate records)");
    }

    private static boolean recentQueueHasUniqueIds(Queue<CollectionRecord> records) {
        HashSet<String> recordIds = new HashSet<>();
        for (CollectionRecord record : records) {
            if (!recordIds.add(record.getRecordId())) return false;
        }
        return true;
    }

    private static void checkRecordIds(Queue<CollectionRecord> records, String[] expectedIds, String name) {
        check(records.size() == expectedIds.length, name + " (size)");
        int index = 0;
        for (CollectionRecord record : records) {
            check(record.getRecordId().equals(expectedIds[index++]), name + " (order)");
        }
    }

    private static boolean containsRecord(Queue<CollectionRecord> records, String recordId) {
        for (CollectionRecord record : records) {
            if (record.getRecordId().equals(recordId)) return true;
        }
        return false;
    }

    private static boolean sameRecordIds(Queue<CollectionRecord> first, Queue<CollectionRecord> second) {
        if (first.size() != second.size()) return false;
        java.util.Iterator<CollectionRecord> firstIterator = first.iterator();
        java.util.Iterator<CollectionRecord> secondIterator = second.iterator();
        while (firstIterator.hasNext()) {
            if (!firstIterator.next().getRecordId().equals(secondIterator.next().getRecordId())) return false;
        }
        return true;
    }

    private static int countRecentRecords(Queue<CollectionRecord> records, String recordId) {
        int count = 0;
        for (CollectionRecord record : records) {
            if (record.getRecordId().equals(recordId)) count++;
        }
        return count;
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

    private static void expectIllegalArgumentExceptionMessage(String messageFragment, Runnable operation) {
        try {
            operation.run();
        } catch (IllegalArgumentException exception) {
            check(exception.getMessage() != null && exception.getMessage().contains(messageFragment),
                    "exception explains deletion block: " + messageFragment);
            return;
        }
        throw new IllegalStateException("Failed: expected IllegalArgumentException containing " + messageFragment);
    }

    private static void expectIllegalStateExceptionMessage(String messageFragment, Runnable operation) {
        try {
            operation.run();
        } catch (IllegalStateException exception) {
            check(exception.getMessage() != null && exception.getMessage().contains(messageFragment),
                    "exception explains DataStore deletion block: " + messageFragment);
            return;
        }
        throw new IllegalStateException("Failed: expected IllegalStateException containing " + messageFragment);
    }

    private static void check(boolean condition, String name) {
        if (!condition) throw new IllegalStateException("Failed: " + name);
    }
}
