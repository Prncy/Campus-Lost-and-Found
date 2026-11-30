package com.group10.lostandfound;

import java.security.SecureRandom;
import java.security.spec.KeySpec;
import java.util.Base64;
import java.util.UUID;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** User account. Passwords are stored as salted PBKDF2 hashes, never plain text. */
public class User {
    public enum Role { STUDENT, CAMPUS_STAFF, COORDINATOR_ADMIN }
    private static final int ITERATIONS = 120_000;
    private static final int KEY_LENGTH = 256;
    private final String userId, fullName, email;
    private final Role role;
    private final String salt, passwordHash;
    private boolean approved;

    public User(String userId, String fullName, String email, Role role,
                String salt, String passwordHash, boolean approved) {
        if (blank(userId) || blank(fullName) || blank(email) || role == null
                || blank(salt) || blank(passwordHash))
            throw new IllegalArgumentException("User fields cannot be empty.");
        this.userId=userId.trim(); this.fullName=fullName.trim();
        this.email=email.trim().toLowerCase(); this.role=role;
        this.salt=salt; this.passwordHash=passwordHash;
        this.approved = role == Role.COORDINATOR_ADMIN ? approved : true;
    }

    /** Compatibility constructor for older code; non-admins are approved automatically. */
    public User(String userId, String fullName, String email, Role role, String salt, String passwordHash) {
        this(userId, fullName, email, role, salt, passwordHash, role != Role.COORDINATOR_ADMIN);
    }

    public static User create(String fullName, String email, String password, Role role) {
        if (password == null || password.length() < 8) throw new IllegalArgumentException("Password must contain at least 8 characters.");
        byte[] saltBytes=new byte[16]; new SecureRandom().nextBytes(saltBytes);
        String salt=Base64.getEncoder().encodeToString(saltBytes);
        boolean approved = role != Role.COORDINATOR_ADMIN;
        return new User(UUID.randomUUID().toString(), fullName, email, role, salt,
                hashPassword(password, salt), approved);
    }

    private static String hashPassword(String password, String salt) {
        PBEKeySpec spec=new PBEKeySpec(password.toCharArray(), Base64.getDecoder().decode(salt), ITERATIONS, KEY_LENGTH);
        try { return Base64.getEncoder().encodeToString(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded()); }
        catch (Exception e) { throw new IllegalStateException("Password hashing is unavailable.", e); }
        finally { spec.clearPassword(); }
    }
    public boolean passwordMatches(String password) {
        if (password == null) return false;
        try {
            byte[] expected=Base64.getDecoder().decode(passwordHash);
            byte[] actual=Base64.getDecoder().decode(hashPassword(password,salt));
            return java.security.MessageDigest.isEqual(expected,actual);
        } catch (IllegalArgumentException ex) { return false; }
    }
    public boolean isApproved(){ return approved; }
    public void setApproved(boolean approved) {
        if (role != Role.COORDINATOR_ADMIN && !approved)
            throw new IllegalArgumentException("Student and Campus Staff accounts are approved automatically.");
        this.approved=approved;
    }
    private static boolean blank(String s){return s==null||s.trim().isEmpty();}
    public String getUserId(){return userId;} public String getFullName(){return fullName;}
    public String getEmail(){return email;} public Role getRole(){return role;}
    public String getSalt(){return salt;} public String getPasswordHash(){return passwordHash;}
}
