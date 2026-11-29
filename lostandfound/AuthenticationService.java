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
        if (users == null || userSaver == null) throw new IllegalArgumentException("Users and saver are required.");
        this.users=users; this.userSaver=userSaver;
    }

    public User register(String fullName, String email, String password, User.Role role) throws IOException {
        if (role == null) throw new IllegalArgumentException("A role is required.");
        if (findByEmail(email) != null) throw new IllegalArgumentException("That email is already registered.");
        User user=User.create(fullName,email,password,role);
        // Admins created after bootstrap always wait for approval.
        if (role == User.Role.COORDINATOR_ADMIN) user.setApproved(false);
        users.add(user);
        try { userSaver.save(users); }
        catch (IOException ex) { users.remove(user); throw ex; }
        return user;
    }

    /** Creates the first approved administrator only when no admin account exists. */
    public User createInitialCoordinator(String fullName, String email, String password) throws IOException {
        for (User u:users) if (u.getRole()==User.Role.COORDINATOR_ADMIN)
            throw new IllegalStateException("A Coordinator/Admin account already exists.");
        User user=User.create(fullName,email,password,User.Role.COORDINATOR_ADMIN);
        user.setApproved(true); users.add(user);
        try { userSaver.save(users); } catch(IOException ex) { users.remove(user); throw ex; }
        return user;
    }

    public User login(String email, String password) {
        User user=findByEmail(email);
        if (user==null || !user.passwordMatches(password)) return null;
        currentUser=user;
        return user;
    }
    public void logout(){ currentUser=null; }
    public User getCurrentUser(){return currentUser;}

    public void approveCoordinator(String targetUserId, User approvingAdmin) throws IOException {
        if (!isApprovedAdmin(approvingAdmin))
            throw new SecurityException("Only an existing approved Coordinator/Admin can approve accounts.");
        User target=findById(targetUserId);
        if (target==null || target.getRole()!=User.Role.COORDINATOR_ADMIN)
            throw new IllegalArgumentException("Pending Coordinator/Admin account not found.");
        if (target.isApproved()) throw new IllegalStateException("This account is already approved.");
        if (target.getUserId().equals(approvingAdmin.getUserId()))
            throw new SecurityException("You cannot approve your own account.");
        target.setApproved(true);
        try { userSaver.save(users); }
        catch(IOException ex) { target.setApproved(false); throw ex; }
    }

    public List<User> getPendingCoordinators() {
        List<User> pending=new ArrayList<>();
        for(User u:users) if(u.getRole()==User.Role.COORDINATOR_ADMIN && !u.isApproved()) pending.add(u);
        return Collections.unmodifiableList(pending);
    }
    public boolean isApprovedAdmin(User user) {
        return user!=null && user.getRole()==User.Role.COORDINATOR_ADMIN && user.isApproved();
    }
    public User findByEmail(String email) {
        if(email==null) return null;
        for(User u:users) if(u.getEmail().equalsIgnoreCase(email.trim())) return u;
        return null;
    }
    public User findById(String id) {
        if(id==null) return null;
        for(User u:users) if(u.getUserId().equals(id)) return u;
        return null;
    }
}
