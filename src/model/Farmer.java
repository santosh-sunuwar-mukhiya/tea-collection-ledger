package model;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

public class Farmer {
    private String farmerId;
    private String fullName;
    private String phone;
    private String villageWard;
    private String joinedDate;

    public Farmer(String farmerId, String fullName, String phone, String villageWard, String joinedDate) {
        String validatedFarmerId = requireText(farmerId, "Farmer ID");
        String validatedFullName = requireText(fullName, "Full name");
        String validatedPhone = requirePhone(phone);
        String validatedVillageWard = requireText(villageWard, "Village / ward");
        requireDate(joinedDate);
        this.farmerId = validatedFarmerId;
        this.fullName = validatedFullName;
        this.phone = validatedPhone;
        this.villageWard = validatedVillageWard;
        this.joinedDate = joinedDate;
    }

    public String getFarmerId() { return farmerId; }
    public void setFarmerId(String farmerId) { this.farmerId = requireText(farmerId, "Farmer ID"); }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = requireText(fullName, "Full name"); }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = requirePhone(phone); }
    public String getVillageWard() { return villageWard; }
    public void setVillageWard(String villageWard) {
        this.villageWard = requireText(villageWard, "Village / ward");
    }
    public String getJoinedDate() { return joinedDate; }
    public void setJoinedDate(String joinedDate) {
        requireDate(joinedDate);
        this.joinedDate = joinedDate;
    }

    private static String requireText(String value, String label) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(label + " is required.");
        }
        return value.trim();
    }

    private static String requirePhone(String phone) {
        String normalizedPhone = requireText(phone, "Phone");
        if (!normalizedPhone.matches("[0-9]{10}")) {
            throw new IllegalArgumentException("Phone must contain exactly 10 digits.");
        }
        return normalizedPhone;
    }

    private static void requireDate(String date) {
        if (date == null || !date.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")) {
            throw new IllegalArgumentException("Joined date must be a valid date in yyyy-MM-dd format.");
        }
        try {
            LocalDate.parse(date);
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException("Joined date must be a valid date in yyyy-MM-dd format.", exception);
        }
    }
}
