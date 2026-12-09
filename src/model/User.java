package model;

public class User {
    public enum Role { ADMIN, FARMER }

    private String username;
    private String password;
    private Role role;
    private String linkedFarmerId;

    public User(String username, String password, Role role, String linkedFarmerId) {
        this.username = username;
        this.password = password;
        this.role = role;
        this.linkedFarmerId = linkedFarmerId;
    }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
    public String getLinkedFarmerId() { return linkedFarmerId; }
    public void setLinkedFarmerId(String linkedFarmerId) { this.linkedFarmerId = linkedFarmerId; }
}
