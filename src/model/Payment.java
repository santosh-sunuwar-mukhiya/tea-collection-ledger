package model;

public class Payment {
    private String paymentId;
    private String farmerId;
    private double totalAmount;
    private String date;
    private String method;

    public Payment(String paymentId, String farmerId, double totalAmount, String date, String method) {
        this.paymentId = paymentId;
        this.farmerId = farmerId;
        this.totalAmount = totalAmount;
        this.date = date;
        this.method = method;
    }

    public String getPaymentId() { return paymentId; }
    public void setPaymentId(String paymentId) { this.paymentId = paymentId; }
    public String getFarmerId() { return farmerId; }
    public void setFarmerId(String farmerId) { this.farmerId = farmerId; }
    public double getTotalAmount() { return totalAmount; }
    public void setTotalAmount(double totalAmount) { this.totalAmount = totalAmount; }
    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }
    public String getMethod() { return method; }
    public void setMethod(String method) { this.method = method; }
}
