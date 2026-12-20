package model;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

public class CollectionRecord {
    private final String recordId;
    private String farmerId;
    private String gradeName;
    private double weightKg;
    private double rateAtTime;
    private String date;
    private boolean paid;

    public CollectionRecord(String recordId, String farmerId, String gradeName, double weightKg,
                            double rateAtTime, String date, boolean paid) {
        requireText(recordId, "Record ID");
        requireText(farmerId, "Farmer ID");
        requireText(gradeName, "Grade name");
        calculateAmount(weightKg, rateAtTime);
        requireDate(date);
        this.recordId = recordId;
        this.farmerId = farmerId;
        this.gradeName = gradeName;
        this.weightKg = weightKg;
        this.rateAtTime = rateAtTime;
        this.date = date;
        this.paid = paid;
    }

    public String getRecordId() { return recordId; }
    public String getFarmerId() { return farmerId; }
    public void setFarmerId(String farmerId) {
        requireText(farmerId, "Farmer ID");
        this.farmerId = farmerId;
    }
    public String getGradeName() { return gradeName; }
    public void setGradeName(String gradeName) {
        requireText(gradeName, "Grade name");
        this.gradeName = gradeName;
    }
    public double getWeightKg() { return weightKg; }
    public void setWeightKg(double weightKg) {
        calculateAmount(weightKg, rateAtTime);
        this.weightKg = weightKg;
    }
    public double getRateAtTime() { return rateAtTime; }
    public void setRateAtTime(double rateAtTime) {
        calculateAmount(weightKg, rateAtTime);
        this.rateAtTime = rateAtTime;
    }
    public void setWeightAndRate(double weightKg, double rateAtTime) {
        calculateAmount(weightKg, rateAtTime);
        this.weightKg = weightKg;
        this.rateAtTime = rateAtTime;
    }
    public double getAmount() { return weightKg * rateAtTime; }
    public String getDate() { return date; }
    public void setDate(String date) {
        requireDate(date);
        this.date = date;
    }
    public boolean isPaid() { return paid; }
    public void setPaid(boolean paid) { this.paid = paid; }

    private static void requireText(String value, String label) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(label + " is required.");
        }
    }

    private static void requirePositiveFinite(double value, String label) {
        if (!Double.isFinite(value) || value <= 0) {
            throw new IllegalArgumentException(label + " must be a positive finite number.");
        }
    }

    public static double calculateAmount(double weightKg, double rateAtTime) {
        requirePositiveFinite(weightKg, "Weight");
        requirePositiveFinite(rateAtTime, "Rate");
        double amount = weightKg * rateAtTime;
        if (!Double.isFinite(amount) || amount <= 0) {
            throw new IllegalArgumentException("Collection amount must be a positive finite number.");
        }
        return amount;
    }

    private static void requireDate(String date) {
        if (date == null || !date.matches("\\d{4}-\\d{2}-\\d{2}")) {
            throw new IllegalArgumentException("Date must be a valid date in yyyy-MM-dd format.");
        }
        try {
            LocalDate.parse(date);
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException("Date must be a valid date in yyyy-MM-dd format.", exception);
        }
    }
}
