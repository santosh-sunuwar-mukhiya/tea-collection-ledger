package model;

public class TeaGrade {
    private String gradeName;
    private double ratePerKg;

    public TeaGrade(String gradeName, double ratePerKg) {
        this.gradeName = requireGradeName(gradeName);
        this.ratePerKg = requireRate(ratePerKg);
    }

    public String getGradeName() { return gradeName; }
    public void setGradeName(String gradeName) { this.gradeName = requireGradeName(gradeName); }
    public double getRatePerKg() { return ratePerKg; }
    public void setRatePerKg(double ratePerKg) { this.ratePerKg = requireRate(ratePerKg); }

    private static String requireGradeName(String gradeName) {
        if (gradeName == null || gradeName.trim().isEmpty()) {
            throw new IllegalArgumentException("Grade name is required.");
        }
        return gradeName.trim();
    }

    private static double requireRate(double ratePerKg) {
        if (!Double.isFinite(ratePerKg) || ratePerKg <= 0) {
            throw new IllegalArgumentException("Rate must be a positive finite number.");
        }
        return ratePerKg;
    }
}
