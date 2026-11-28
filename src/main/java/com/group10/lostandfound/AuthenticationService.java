package com.group10.lostandfound;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Manages user registration, authentication and account authorization.
 *
 * User records are currently stored in memory.
 * CSV persistence will be integrated separately.
 */
public class AuthenticationService {

    private final List<User> users;
    private User currentUser;

    public AuthenticationService() {
        this.users = new ArrayList<>();
        this.currentUser = null;
    }

    /**
     * Registers a Student or Campus Staff account.
     * Coordinator/Admin registration is not available publicly.
     */
    public User register(String fullName, String email,
                         char[] password, UserRole role) {

        try {
            validateUserDetails(fullName, email, password);

            if (role != UserRole.STUDENT
                    && role != UserRole.CAMPUS_STAFF) {
                throw new IllegalArgumentException(
                        "You cannot register with this role.");
            }

            if (emailExists(email)) {
                throw new IllegalArgumentException(
                        "An account with this email already exists.");
            }

            String passwordHash = PasswordUtil.hashPassword(password);

            User user = new User(
                    generateUserId(),
                    fullName.trim(),
                    normalizeEmail(email),
                    passwordHash,
                    role,
                    true
            );

            users.add(user);
            return user;

        } finally {
            clearPassword(password);
        }
    }

    /**
     * Authenticates a user using their email and password.
     */
    public boolean login(String email, char[] password) {

        try {
            if (currentUser != null || email == null || password == null) {
                return false;
            }

            String normalizedEmail = normalizeEmail(email);

            for (User user : users) {

                if (user.getEmail().equals(normalizedEmail)
                        && user.isApproved()
                        && PasswordUtil.verifyPassword(
                                password, user.getPasswordHash())) {

                    currentUser = user;
                    return true;
                }
            }

            return false;

        } finally {
            clearPassword(password);
        }
    }

    /**
     * Ends the current user's session.
     */
    public void logout() {
        currentUser = null;
    }

    /**
     * Returns the currently logged-in user.
     */
    public User getCurrentUser() {
        return currentUser;
    }

    /**
     * Checks whether a user is currently logged in.
     */
    public boolean isLoggedIn() {
        return currentUser != null;
    }

    /**
     * Allows the first Coordinator/Admin account to be initialized.
     *
     * This method is package-private so ordinary public registration
     * cannot create an administrator account.
     */
    User initializeFirstCoordinatorAdmin(String fullName,
                                         String email,
                                         char[] password) {

        try {
            validateUserDetails(fullName, email, password);

            if (hasCoordinatorAdmin()) {
                throw new IllegalStateException(
                        "An initial Coordinator/Admin already exists.");
            }

            if (emailExists(email)) {
                throw new IllegalArgumentException(
                        "An account with this email already exists.");
            }

            String passwordHash = PasswordUtil.hashPassword(password);

            User admin = new User(
                    generateUserId(),
                    fullName.trim(),
                    normalizeEmail(email),
                    passwordHash,
                    UserRole.COORDINATOR_ADMIN,
                    true
            );

            users.add(admin);
            return admin;

        } finally {
            clearPassword(password);
        }
    }

    /**
     * Allows an existing Coordinator/Admin to create a pending
     * Coordinator/Admin account.
     */
    public User createCoordinatorAdmin(User requestingAdmin,
                                       String fullName,
                                       String email,
                                       char[] password) {

        try {
            requireAdministrator(requestingAdmin);
            validateUserDetails(fullName, email, password);

            if (emailExists(email)) {
                throw new IllegalArgumentException(
                        "An account with this email already exists.");
            }

            String passwordHash = PasswordUtil.hashPassword(password);

            User admin = new User(
                    generateUserId(),
                    fullName.trim(),
                    normalizeEmail(email),
                    passwordHash,
                    UserRole.COORDINATOR_ADMIN,
                    false
            );

            users.add(admin);
            return admin;

        } finally {
            clearPassword(password);
        }
    }

    /**
     * Allows an existing Coordinator/Admin to approve another
     * Coordinator/Admin account.
     */
    public void approveCoordinatorAdmin(User approvingAdmin,
                                        String userId) {

        requireAdministrator(approvingAdmin);

        for (User user : users) {

            if (user.getUserId().equals(userId)
                    && user.getRole() == UserRole.COORDINATOR_ADMIN) {

                if (user.isApproved()) {
                    throw new IllegalStateException(
                            "This administrator account is already approved.");
                }

                user.setApproved(true);
                return;
            }
        }

        throw new IllegalArgumentException(
                "Pending Coordinator/Admin account not found.");
    }

    /**
     * Returns a copy of the registered users.
     */
    public List<User> getUsers() {
        return new ArrayList<>(users);
    }

    /**
     * Checks whether an approved Coordinator/Admin already exists.
     */
    private boolean hasCoordinatorAdmin() {

        for (User user : users) {
            if (user.getRole() == UserRole.COORDINATOR_ADMIN) {
                return true;
            }
        }

        return false;
    }

    /**
     * Ensures administrative actions are performed by the
     * currently logged-in, approved Coordinator/Admin.
     */
    private void requireAdministrator(User requestingAdmin) {

        if (requestingAdmin == null
                || currentUser != requestingAdmin
                || !requestingAdmin.isApproved()
                || requestingAdmin.getRole()
                        != UserRole.COORDINATOR_ADMIN) {

            throw new SecurityException(
                    "Only the logged-in Coordinator/Admin can perform this action.");
        }
    }

    private boolean emailExists(String email) {

        String normalizedEmail = normalizeEmail(email);

        for (User user : users) {
            if (user.getEmail().equals(normalizedEmail)) {
                return true;
            }
        }

        return false;
    }

    private void validateUserDetails(String fullName,
                                     String email,
                                     char[] password) {

        if (fullName == null || fullName.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Full name cannot be empty.");
        }

        if (email == null
                || !email.trim().matches(
                        "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {
            throw new IllegalArgumentException(
                    "Please enter a valid email address.");
        }

        if (password == null || password.length < 8) {
            throw new IllegalArgumentException(
                    "Password must contain at least 8 characters.");
        }

        if (password.length > 128) {
            throw new IllegalArgumentException(
                    "Password cannot exceed 128 characters.");
        }
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(java.util.Locale.ROOT);
    }

    private String generateUserId() {
        return UUID.randomUUID().toString();
    }

    private void clearPassword(char[] password) {
        if (password != null) {
            java.util.Arrays.fill(password, '\0');
        }
    }
}
