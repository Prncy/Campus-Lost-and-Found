
package com.group10.lostandfound;

/**
 * Represents a registered user of the Campus Lost and Found system.
 */
public class User {

    private final String userId;
    private final String fullName;
    private final String email;
    private final String salt;
    private final String passwordHash;
    private final UserRole role;
    private boolean approved;

    /**
     * Creates a user account.
     *
     * @param userId unique user identifier
     * @param fullName user's full name
     * @param email user's email address
     * @param salt randomly generated password salt
     * @param passwordHash securely derived password hash
     * @param role user's assigned role
     * @param approved whether the account is approved
     */
    User(String userId, String fullName, String email,
         String salt, String passwordHash,
         UserRole role, boolean approved) {

        this.userId = userId;
        this.fullName = fullName;
        this.email = email;
        this.salt = salt;
        this.passwordHash = passwordHash;
        this.role = role;
        this.approved = approved;
    }

    public String getUserId() {
        return userId;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public String getSalt() {
        return salt;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public UserRole getRole() {
        return role;
    }

    public boolean isApproved() {
        return approved;
    }

    /**
     * Changes the approval status of an account.
     * Package-private so approval is controlled by application services.
     */
    void setApproved(boolean approved) {
        this.approved = approved;
    }

    @Override
    public String toString() {
        return "User{" +
                "userId='" + userId + '\'' +
                ", fullName='" + fullName + '\'' +
                ", email='" + email + '\'' +
                ", role=" + role +
                ", approved=" + approved +
                '}';
    }
}
