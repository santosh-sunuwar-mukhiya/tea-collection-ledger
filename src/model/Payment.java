package model;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

public class Payment {
    private String paymentId;
    private String farmerId;
    private double totalAmount;
    private String date;
    private String method;

    public Payment(String paymentId, String farmerId, double totalAmount, String date, String method) {
        String validatedPaymentId = requireText(paymentId, "Payment ID");
        String validatedFarmerId = requireText(farmerId, "Farmer ID");
        requirePositiveFinite(totalAmount);
        requireDate(date);
        String validatedMethod = requireMethod(method);
        this.paymentId = validatedPaymentId;
        this.farmerId = validatedFarmerId;
        this.totalAmount = totalAmount;
        this.date = date;
        this.method = validatedMethod;
    }

    public String getPaymentId() { return paymentId; }
    public void setPaymentId(String paymentId) { this.paymentId = requireText(paymentId, "Payment ID"); }
    public String getFarmerId() { return farmerId; }
    public void setFarmerId(String farmerId) { this.farmerId = requireText(farmerId, "Farmer ID"); }
    public double getTotalAmount() { return totalAmount; }
    public void setTotalAmount(double totalAmount) { this.totalAmount = requirePositiveFinite(totalAmount); }
    public String getDate() { return date; }
    public void setDate(String date) {
        requireDate(date);
        this.date = date;
    }
    public String getMethod() { return method; }
    public void setMethod(String method) { this.method = requireMethod(method); }

    private static String requireText(String value, String label) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(label + " is required.");
        }
        return value.trim();
    }

    private static double requirePositiveFinite(double amount) {
        if (!Double.isFinite(amount) || amount <= 0) {
            throw new IllegalArgumentException("Payment amount must be a positive finite number.");
        }
        return amount;
    }

    private static void requireDate(String date) {
        if (date == null || !date.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")) {
            throw new IllegalArgumentException("Payment date must be a valid date in yyyy-MM-dd format.");
        }
        try {
            LocalDate.parse(date);
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException("Payment date must be a valid date in yyyy-MM-dd format.", exception);
        }
    }

    private static String requireMethod(String method) {
        String normalizedMethod = requireText(method, "Payment method");
        if (!"Cash".equals(normalizedMethod) && !"Bank Transfer".equals(normalizedMethod)
                && !"eSewa".equals(normalizedMethod)) {
            throw new IllegalArgumentException("Payment method must be Cash, Bank Transfer, or eSewa.");
        }
        return normalizedMethod;
    }
}
