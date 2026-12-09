package model;

public class Farmer {
    private String farmerId;
    private String fullName;
    private String phone;
    private String villageWard;
    private String joinedDate;

    public Farmer(String farmerId, String fullName, String phone, String villageWard, String joinedDate) {
        this.farmerId = farmerId;
        this.fullName = fullName;
        this.phone = phone;
        this.villageWard = villageWard;
        this.joinedDate = joinedDate;
    }

    public String getFarmerId() { return farmerId; }
    public void setFarmerId(String farmerId) { this.farmerId = farmerId; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getVillageWard() { return villageWard; }
    public void setVillageWard(String villageWard) { this.villageWard = villageWard; }
    public String getJoinedDate() { return joinedDate; }
    public void setJoinedDate(String joinedDate) { this.joinedDate = joinedDate; }
}
