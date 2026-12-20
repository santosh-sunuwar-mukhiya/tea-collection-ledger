package model;

import java.time.LocalDate;
import java.util.ArrayList;

public final class SeedData {
    private SeedData() { }

    public static void load(DataStore store) {
        store.setGrade(0, new TeaGrade("Premium", 90));
        store.setGrade(1, new TeaGrade("Grade A", 75));
        store.setGrade(2, new TeaGrade("Grade B", 60));
        store.setGrade(3, new TeaGrade("Grade C", 45));

        String[][] farmers = {
                {"F001", "Sita Rai", "9812345601", "Ilam Bazaar"},
                {"F002", "Bikash Limbu", "9812345602", "Soktim"},
                {"F003", "Maya Gurung", "9812345603", "Fikkal"},
                {"F004", "Dawa Sherpa", "9812345604", "Sri Antu"},
                {"F005", "Nirmala Tamang", "9812345605", "Mangalbare"},
                {"F006", "Kiran Rai", "9812345606", "Kanyam"},
                {"F007", "Pemba Lepcha", "9812345607", "Pashupatinagar"},
                {"F008", "Anita Limbu", "9812345608", "Ilam Bazaar"},
                {"F009", "Ramesh Rai", "9812345609", "Fikkal"},
                {"F010", "Laxmi Tamang", "9812345610", "Sri Antu"},
                {"F011", "Pasang Sherpa", "9812345611", "Kanyam"},
                {"F012", "Suman Gurung", "9812345612", "Mangalbare"}
        };
        for (String[] row : farmers) {
            Farmer farmer = new Farmer(row[0], row[1], row[2], row[3], LocalDate.now().minusDays(90).toString());
            store.addFarmer(farmer);
            store.addUser(new User(row[0], "1234", User.Role.FARMER, row[0]));
        }
        store.addUser(new User("admin", "admin123", User.Role.ADMIN, null));

        TeaGrade[] grades = store.getGrades();
        ArrayList<CollectionRecord> seededRecords = new ArrayList<>();
        int serial = 1;
        for (int day = 13; day >= 0; day--) {
            for (int farmerIndex = 0; farmerIndex < 4; farmerIndex++) {
                String farmerId = farmers[(day + farmerIndex * 3) % farmers.length][0];
                TeaGrade grade = grades[(day + farmerIndex) % grades.length];
                double weight = 8.5 + ((day * 7 + farmerIndex * 11) % 25) * 0.6;
                int farmerNumber = Integer.parseInt(farmerId.substring(1));
                boolean paid = day >= 7 && farmerNumber <= 6;
                CollectionRecord record = new CollectionRecord(
                        String.format("C%03d", serial++), farmerId, grade.getGradeName(),
                        weight, grade.getRatePerKg(), LocalDate.now().minusDays(day).toString(), paid);
                store.addCollectionRecord(record);
                seededRecords.add(record);
            }
        }

        double[] paidTotals = new double[farmers.length];
        for (CollectionRecord record : seededRecords) {
            if (record.isPaid()) {
                int farmerIndex = Integer.parseInt(record.getFarmerId().substring(1)) - 1;
                paidTotals[farmerIndex] += record.getAmount();
                if (!Double.isFinite(paidTotals[farmerIndex])) {
                    throw new ArithmeticException("Seeded farmer payment total exceeds the finite numeric range.");
                }
            }
        }
        int paymentNumber = 1;
        for (int i = 0; i < paidTotals.length; i++) {
            if (paidTotals[i] > 0) {
                String method = i % 3 == 0 ? "Cash" : i % 3 == 1 ? "Bank Transfer" : "eSewa";
                store.addPayment(new Payment(String.format("P%03d", paymentNumber++), farmers[i][0],
                        paidTotals[i], LocalDate.now().minusDays(6).toString(), method));
            }
        }
    }
}
