package model;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;

public final class User {
    public enum Role { ADMIN, FARMER }

    private static final int PASSWORD_ITERATIONS = 120_000;
    private static final int SALT_LENGTH = 16;
    private static final int HASH_LENGTH = 256;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final String username;
    private final byte[] passwordSalt;
    private final byte[] passwordHash;
    private final Role role;
    private final String linkedFarmerId;

    public User(String username, String password, Role role, String linkedFarmerId) {
        if (username == null || username.trim().isEmpty()) {
            throw new IllegalArgumentException("Username is required.");
        }
        if (password == null || password.isEmpty()) {
            throw new IllegalArgumentException("Password is required.");
        }
        if (role == null) throw new IllegalArgumentException("User role is required.");
        this.username = username.trim();
        this.passwordSalt = new byte[SALT_LENGTH];
        RANDOM.nextBytes(this.passwordSalt);
        this.passwordHash = hashPassword(password.toCharArray(), this.passwordSalt);
        this.role = role;
        this.linkedFarmerId = linkedFarmerId;
    }

    private User(String username, byte[] passwordSalt, byte[] passwordHash, Role role, String linkedFarmerId) {
        this.username = username;
        this.passwordSalt = passwordSalt.clone();
        this.passwordHash = passwordHash.clone();
        this.role = role;
        this.linkedFarmerId = linkedFarmerId;
    }

    public String getUsername() { return username; }
    public Role getRole() { return role; }
    public String getLinkedFarmerId() { return linkedFarmerId; }

    byte[] copyPasswordSalt() { return passwordSalt.clone(); }
    byte[] copyPasswordHash() { return passwordHash.clone(); }

    static User restore(String username, byte[] passwordSalt, byte[] passwordHash,
                        Role role, String linkedFarmerId) {
        if (username == null || username.trim().isEmpty()) {
            throw new IllegalArgumentException("Username is required.");
        }
        if (passwordSalt == null || passwordSalt.length != SALT_LENGTH) {
            throw new IllegalArgumentException("Password salt must contain " + SALT_LENGTH + " bytes.");
        }
        if (passwordHash == null || passwordHash.length != HASH_LENGTH / 8) {
            throw new IllegalArgumentException("Password hash must contain " + HASH_LENGTH / 8 + " bytes.");
        }
        if (role == null) throw new IllegalArgumentException("User role is required.");
        return new User(username.trim(), passwordSalt, passwordHash, role, linkedFarmerId);
    }

    public boolean passwordMatches(String password) {
        if (password == null) return false;
        char[] candidate = password.toCharArray();
        PBEKeySpec spec = new PBEKeySpec(candidate, passwordSalt, PASSWORD_ITERATIONS, HASH_LENGTH);
        try {
            byte[] candidateHash = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
            return MessageDigest.isEqual(passwordHash, candidateHash);
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Unable to verify password.", exception);
        } finally {
            spec.clearPassword();
            Arrays.fill(candidate, '\0');
        }
    }

    public User withIdentity(String username, String linkedFarmerId) {
        return new User(username, passwordSalt, passwordHash, role, linkedFarmerId);
    }

    private static byte[] hashPassword(char[] password, byte[] salt) {
        PBEKeySpec spec = new PBEKeySpec(password, salt, PASSWORD_ITERATIONS, HASH_LENGTH);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Unable to hash password.", exception);
        } finally {
            spec.clearPassword();
            Arrays.fill(password, '\0');
        }
    }
}
