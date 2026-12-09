package model;

public class TeaGrade {
    private String gradeName;
    private double ratePerKg;

    public TeaGrade(String gradeName, double ratePerKg) {
        this.gradeName = gradeName;
        this.ratePerKg = ratePerKg;
    }

    public String getGradeName() { return gradeName; }
    public void setGradeName(String gradeName) { this.gradeName = gradeName; }
    public double getRatePerKg() { return ratePerKg; }
    public void setRatePerKg(double ratePerKg) { this.ratePerKg = ratePerKg; }
}
