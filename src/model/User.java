package model;

/**
 * In-memory session identity created after a successful sign-in.
 * This class deliberately holds no password, PIN, salt, or hash data.
 */
public final class User {
    public enum Role { ADMIN, FARMER }

    private final String username;
    private final Role role;
    private final String linkedFarmerId;

    public User(String username, Role role, String linkedFarmerId) {
        if (username == null || username.trim().isEmpty()) {
            throw new IllegalArgumentException("Username is required.");
        }
        if (role == null) throw new IllegalArgumentException("User role is required.");
        if (linkedFarmerId != null && linkedFarmerId.trim().isEmpty()) {
            throw new IllegalArgumentException("Linked farmer ID cannot be blank.");
        }
        this.username = username.trim();
        this.role = role;
        this.linkedFarmerId = linkedFarmerId == null ? null : linkedFarmerId.trim();
    }

    public String getUsername() { return username; }
    public Role getRole() { return role; }
    public String getLinkedFarmerId() { return linkedFarmerId; }
}
