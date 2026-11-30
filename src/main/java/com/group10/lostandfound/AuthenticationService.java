package com.group10.lostandfound;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Handles registration, authentication, logout and Coordinator/Admin approval. */
public class AuthenticationService {
    private final List<User> users;
    private final UserSaver userSaver;
    private User currentUser;

    public AuthenticationService(List<User> users, UserSaver userSaver) {
        if (users == null || userSaver == null) {
            throw new IllegalArgumentException("Users and saver are required.");
        }
        this.users = users;
        this.userSaver = userSaver;
    }

    /**
     * Registers students and campus staff immediately.
     * Further Coordinator/Admin accounts can only be requested after an approved
     * initial administrator exists.
     */
    public User register(String fullName, String email, String password, User.Role role) throws IOException {
        if (role == null) {
            throw new IllegalArgumentException("A role is required.");
        }
        if (findByEmail(email) != null) {
            throw new IllegalArgumentException("That email is already registered.");
        }
        if (role == User.Role.COORDINATOR_ADMIN && !hasApprovedCoordinator()) {
            throw new IllegalStateException(
                    "The initial administrator must be created through first-time setup before additional admin accounts can be requested.");
        }

        User user = User.create(fullName, email, password, role);
        if (role == User.Role.COORDINATOR_ADMIN) {
            user.setApproved(false);
        }
        users.add(user);
        try {
            userSaver.save(users);
        } catch (IOException ex) {
            users.remove(user);
            throw ex;
        }
        return user;
    }

    /** Creates the first approved administrator, and only when no admin exists. */
    public User createInitialCoordinator(String fullName, String email, String password) throws IOException {
        if (hasApprovedCoordinator()) {
            throw new IllegalStateException("An approved Coordinator/Admin account already exists.");
        }
        if (findByEmail(email) != null) {
            throw new IllegalArgumentException("That email is already registered.");
        }

        User user = User.create(fullName, email, password, User.Role.COORDINATOR_ADMIN);
        user.setApproved(true);
        users.add(user);
        try {
            userSaver.save(users);
        } catch (IOException ex) {
            users.remove(user);
            throw ex;
        }
        return user;
    }

    /**
     * Returns the authenticated user, or null for invalid credentials or an
     * administrator whose request has not yet been approved.
     */
    public User login(String email, String password) {
        currentUser = null;
        User user = findByEmail(email);
        if (user == null || !user.passwordMatches(password)) {
            return null;
        }
        if (user.getRole() == User.Role.COORDINATOR_ADMIN && !user.isApproved()) {
            return null;
        }
        currentUser = user;
        return user;
    }

    /** Allows the UI to distinguish a pending admin from incorrect credentials. */
    public boolean isPendingCoordinator(String email) {
        User user = findByEmail(email);
        return user != null
                && user.getRole() == User.Role.COORDINATOR_ADMIN
                && !user.isApproved();
    }

    public void logout() {
        currentUser = null;
    }

    public User getCurrentUser() {
        return currentUser;
    }

    public void approveCoordinator(String targetUserId, User approvingAdmin) throws IOException {
        if (!isApprovedAdmin(approvingAdmin)) {
            throw new SecurityException("Only an existing approved Coordinator/Admin can approve accounts.");
        }

        User target = findById(targetUserId);
        if (target == null || target.getRole() != User.Role.COORDINATOR_ADMIN) {
            throw new IllegalArgumentException("Coordinator/Admin account not found.");
        }
        if (target.isApproved()) {
            throw new IllegalStateException("This account is already approved.");
        }
        if (target.getUserId().equals(approvingAdmin.getUserId())) {
            throw new SecurityException("You cannot approve your own account.");
        }

        target.setApproved(true);
        try {
            userSaver.save(users);
        } catch (IOException ex) {
            target.setApproved(false);
            throw ex;
        }
    }

    public List<User> getPendingCoordinators() {
        List<User> pending = new ArrayList<>();
        for (User user : users) {
            if (user.getRole() == User.Role.COORDINATOR_ADMIN && !user.isApproved()) {
                pending.add(user);
            }
        }
        return Collections.unmodifiableList(pending);
    }

    /** Checks both the role and that the supplied account is a stored approved user. */
    public boolean isApprovedAdmin(User user) {
        if (user == null || user.getRole() != User.Role.COORDINATOR_ADMIN || !user.isApproved()) {
            return false;
        }
        User storedUser = findById(user.getUserId());
        return storedUser != null && storedUser.isApproved()
                && storedUser.getRole() == User.Role.COORDINATOR_ADMIN;
    }

    public boolean hasApprovedCoordinator() {
        for (User user : users) {
            if (user.getRole() == User.Role.COORDINATOR_ADMIN && user.isApproved()) {
                return true;
            }
        }
        return false;
    }

    public boolean hasAnyCoordinator() {
        for (User user : users) {
            if (user.getRole() == User.Role.COORDINATOR_ADMIN) {
                return true;
            }
        }
        return false;
    }

    public User findByEmail(String email) {
        if (email == null) {
            return null;
        }
        for (User user : users) {
            if (user.getEmail().equalsIgnoreCase(email.trim())) {
                return user;
            }
        }
        return null;
    }

    public User findById(String id) {
        if (id == null) {
            return null;
        }
        for (User user : users) {
            if (user.getUserId().equals(id)) {
                return user;
            }
        }
        return null;
    }
}
