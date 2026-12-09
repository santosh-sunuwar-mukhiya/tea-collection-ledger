package model;

public class CollectionRecord {
    private String recordId;
    private String farmerId;
    private String gradeName;
    private double weightKg;
    private double rateAtTime;
    private double amount;
    private String date;
    private boolean paid;

    public CollectionRecord(String recordId, String farmerId, String gradeName, double weightKg,
                            double rateAtTime, String date, boolean paid) {
        this.recordId = recordId;
        this.farmerId = farmerId;
        this.gradeName = gradeName;
        this.weightKg = weightKg;
        this.rateAtTime = rateAtTime;
        this.amount = weightKg * rateAtTime;
        this.date = date;
        this.paid = paid;
    }

    public String getRecordId() { return recordId; }
    public void setRecordId(String recordId) { this.recordId = recordId; }
    public String getFarmerId() { return farmerId; }
    public void setFarmerId(String farmerId) { this.farmerId = farmerId; }
    public String getGradeName() { return gradeName; }
    public void setGradeName(String gradeName) { this.gradeName = gradeName; }
    public double getWeightKg() { return weightKg; }
    public void setWeightKg(double weightKg) { this.weightKg = weightKg; this.amount = weightKg * rateAtTime; }
    public double getRateAtTime() { return rateAtTime; }
    public void setRateAtTime(double rateAtTime) { this.rateAtTime = rateAtTime; this.amount = weightKg * rateAtTime; }
    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }
    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }
    public boolean isPaid() { return paid; }
    public void setPaid(boolean paid) { this.paid = paid; }
}
