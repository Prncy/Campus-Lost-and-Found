
package com.group10.lostandfound;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Manages user registration, authentication and account authorization.
 * User records can be saved through a supplied UserSaver.
 */
public class AuthenticationService {

    private final List<User> users;
    private final UserSaver userSaver;
    private User currentUser;

    /**
     * Creates an in-memory authentication service.
     * This constructor preserves compatibility with existing tests.
     */
    public AuthenticationService() {
        this(new ArrayList<>(), users -> {});
    }

    /**
     * Creates an authentication service using an existing user list
     * and a mechanism for saving user records.
     *
     * @param users existing user records
     * @param userSaver mechanism used to save user records
     */
    public AuthenticationService(List<User> users, UserSaver userSaver) {
        this.users = Objects.requireNonNull(users, "Users cannot be null.");
        this.userSaver = Objects.requireNonNull(
                userSaver, "UserSaver cannot be null.");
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

            String salt = PasswordUtil.generateSalt();
            String passwordHash =
                    PasswordUtil.hashPassword(password, salt);

            User user = new User(
                    generateUserId(),
                    fullName.trim(),
                    normalizeEmail(email),
                    salt,
                    passwordHash,
                    role,
                    true
            );

            addUserAndSave(user);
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
                                password,
                                user.getSalt(),
                                user.getPasswordHash())) {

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

            String salt = PasswordUtil.generateSalt();
            String passwordHash =
                    PasswordUtil.hashPassword(password, salt);

            User admin = new User(
                    generateUserId(),
                    fullName.trim(),
                    normalizeEmail(email),
                    salt,
                    passwordHash,
                    UserRole.COORDINATOR_ADMIN,
                    true
            );

            addUserAndSave(admin);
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

            String salt = PasswordUtil.generateSalt();
            String passwordHash =
                    PasswordUtil.hashPassword(password, salt);

            User admin = new User(
                    generateUserId(),
                    fullName.trim(),
                    normalizeEmail(email),
                    salt,
                    passwordHash,
                    UserRole.COORDINATOR_ADMIN,
                    false
            );

            addUserAndSave(admin);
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

                try {
                    saveUsers();
                } catch (RuntimeException e) {
                    user.setApproved(false);
                    throw e;
                }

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
     * Adds a user and saves the updated records.
     * If saving fails, the new user is removed.
     */
    private void addUserAndSave(User user) {

        users.add(user);

        try {
            saveUsers();
        } catch (RuntimeException e) {
            users.remove(user);
            throw e;
        }
    }

    /**
     * Saves a defensive copy of the user records.
     */
    private void saveUsers() {

        try {
            userSaver.save(new ArrayList<>(users));
        } catch (IOException e) {
            throw new UncheckedIOException(
                    "Could not save user records.", e);
        }
    }

    /**
     * Checks whether a Coordinator/Admin account already exists.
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
