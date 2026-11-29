
package com.group10.lostandfound;

import java.io.IOException;
import java.util.List;
import java.util.Scanner;

/**
 * Entry point for the Campus Lost and Found application.
 * Handles startup, authentication and application menus.
 */
public class Main {

    public static void main(String[] args) {

        try (Scanner input = new Scanner(System.in)) {

            UserCsvStorage storage = new UserCsvStorage();

            AuthenticationService auth;

            try {
                auth = new AuthenticationService(
                        storage.loadUsers(),
                        storage::saveUsers
                );
            } catch (IOException e) {
                System.out.println("Could not load user records: "
                        + e.getMessage());
                return;
            }

            System.out.println("========================================");
            System.out.println("       CAMPUS LOST AND FOUND");
            System.out.println("========================================");

            if (!hasCoordinatorAdmin(auth)) {
                initializeFirstAdmin(input, auth);
            }

            LostAndFoundSystem system =
                    new LostAndFoundSystem(input);

            boolean running = true;

            while (running) {

                displayAuthenticationMenu();

                int choice = readChoice(input, 3);

                switch (choice) {

                    case 1:
                        registerUser(input, auth);
                        break;

                    case 2:
                        if (loginUser(input, auth)) {
                            runUserMenu(input, auth, system);
                            auth.logout();
                            System.out.println("\nYou have been logged out.");
                        }
                        break;

                    case 3:
                        System.out.println(
                                "Thank you for using Campus Lost and Found!");
                        running = false;
                        break;
                }
            }
        }
    }

    /**
     * Checks whether any Coordinator/Admin account exists.
     */
    private static boolean hasCoordinatorAdmin(
            AuthenticationService auth) {

        for (User user : auth.getUsers()) {

            if (user.getRole() == UserRole.COORDINATOR_ADMIN) {
                return true;
            }
        }

        return false;
    }

    /**
     * Creates the first approved Coordinator/Admin account.
     */
    private static void initializeFirstAdmin(
            Scanner input,
            AuthenticationService auth) {

        System.out.println("\n===== INITIAL ADMINISTRATOR SETUP =====");
        System.out.println(
                "No Coordinator/Admin account exists yet.");

        try {
            System.out.print("Full name: ");
            String fullName = input.nextLine().trim();

            System.out.print("Email address: ");
            String email = input.nextLine().trim();

            char[] password = readPassword(
                    input, "Create password: ");

            User admin = auth.initializeFirstCoordinatorAdmin(
                    fullName, email, password);

            System.out.println("\nAdministrator account created.");
            System.out.println("User ID: " + admin.getUserId());
            System.out.println("Role: " + admin.getRole());
            System.out.println("Approved: " + admin.isApproved());

        } catch (RuntimeException e) {
            System.out.println(
                    "Administrator setup failed: " + e.getMessage());
            System.out.println(
                    "Restart the application to try again.");
            throw e;
        }
    }

    /**
     * Displays the registration and login menu.
     */
    private static void displayAuthenticationMenu() {

        System.out.println("\n========================================");
        System.out.println("          ACCOUNT ACCESS");
        System.out.println("========================================");
        System.out.println("1. Register");
        System.out.println("2. Login");
        System.out.println("3. Exit");
        System.out.println("========================================");
        System.out.print("Enter your choice: ");
    }

    /**
     * Registers a Student or Campus Staff account.
     */
    private static void registerUser(
            Scanner input,
            AuthenticationService auth) {

        System.out.println("\n===== USER REGISTRATION =====");

        System.out.print("Full name: ");
        String fullName = input.nextLine().trim();

        System.out.print("Email address: ");
        String email = input.nextLine().trim();

        System.out.println("\nSelect account type:");
        System.out.println("1. Student");
        System.out.println("2. Campus Staff");

        int roleChoice = readChoice(input, 2);

        UserRole role = roleChoice == 1
                ? UserRole.STUDENT
                : UserRole.CAMPUS_STAFF;

        char[] password = readPassword(
                input, "Create password (minimum 8 characters): ");

        try {
            User user = auth.register(
                    fullName, email, password, role);

            System.out.println("\nRegistration successful.");
            System.out.println("Your User ID: " + user.getUserId());
            System.out.println("Your role: " + user.getRole());
            System.out.println("You can now log in.");

        } catch (RuntimeException e) {
            System.out.println(
                    "Registration failed: " + e.getMessage());
        }
    }

    /**
     * Authenticates an existing user.
     */
    private static boolean loginUser(
            Scanner input,
            AuthenticationService auth) {

        System.out.println("\n===== USER LOGIN =====");

        System.out.print("Email address: ");
        String email = input.nextLine().trim();

        char[] password = readPassword(input, "Password: ");

        if (auth.login(email, password)) {

            User user = auth.getCurrentUser();

            System.out.println("\nLogin successful.");
            System.out.println("Welcome, " + user.getFullName());
            System.out.println("Role: " + user.getRole());

            return true;
        }

        System.out.println(
                "\nLogin failed. Check your credentials or account approval.");

        return false;
    }

    /**
     * Displays the menu available to an authenticated user.
     */
    private static void runUserMenu(
            Scanner input,
            AuthenticationService auth,
            LostAndFoundSystem system) {

        User currentUser = auth.getCurrentUser();

        boolean isAdmin =
                currentUser.getRole() == UserRole.COORDINATOR_ADMIN;

        boolean loggedIn = true;

        while (loggedIn) {

            displayUserMenu(isAdmin);

            int maximumChoice = isAdmin ? 7 : 5;
            int choice = readChoice(input, maximumChoice);

            switch (choice) {

                case 1:
                    system.reportLostItem();
                    break;

                case 2:
                    system.reportFoundItem();
                    break;

                case 3:
                    system.searchReports();
                    break;

                case 4:
                    system.viewReports();
                    break;

                case 5:
                    if (isAdmin) {
                        createAdminAccount(input, auth);
                    } else {
                        loggedIn = false;
                    }
                    break;

                case 6:
                    approveAdminAccount(input, auth);
                    break;

                case 7:
                    loggedIn = false;
                    break;
            }
        }
    }

    /**
     * Displays the appropriate menu for the logged-in role.
     */
    private static void displayUserMenu(boolean isAdmin) {

        System.out.println("\n========================================");
        System.out.println("       CAMPUS LOST AND FOUND");
        System.out.println("========================================");
        System.out.println("1. Report a Lost Item");
        System.out.println("2. Report a Found Item");
        System.out.println("3. Search Reports");
        System.out.println("4. View Reports");

        if (isAdmin) {
            System.out.println("5. Create Coordinator/Admin Account");
            System.out.println("6. Approve Coordinator/Admin Account");
            System.out.println("7. Logout");
        } else {
            System.out.println("5. Logout");
        }

        System.out.println("========================================");
        System.out.print("Enter your choice: ");
    }

    /**
     * Allows an approved Coordinator/Admin to create
     * another pending Coordinator/Admin account.
     */
    private static void createAdminAccount(
            Scanner input,
            AuthenticationService auth) {

        System.out.println(
                "\n===== CREATE COORDINATOR/ADMIN ACCOUNT =====");

        System.out.print("Full name: ");
        String fullName = input.nextLine().trim();

        System.out.print("Email address: ");
        String email = input.nextLine().trim();

        char[] password = readPassword(
                input, "Create password (minimum 8 characters): ");

        try {
            User admin = auth.createCoordinatorAdmin(
                    auth.getCurrentUser(),
                    fullName,
                    email,
                    password
            );

            System.out.println("\nAccount created successfully.");
            System.out.println("User ID: " + admin.getUserId());
            System.out.println("Approval status: Pending");

        } catch (RuntimeException e) {
            System.out.println(
                    "Account creation failed: " + e.getMessage());
        }
    }

    /**
     * Allows an approved Coordinator/Admin to approve
     * another pending Coordinator/Admin account.
     */
    private static void approveAdminAccount(
            Scanner input,
            AuthenticationService auth) {

        System.out.println(
                "\n===== APPROVE COORDINATOR/ADMIN ACCOUNT =====");

        List<User> users = auth.getUsers();
        int pendingCount = 0;

        for (User user : users) {

            if (user.getRole() == UserRole.COORDINATOR_ADMIN
                    && !user.isApproved()) {

                System.out.println("\nUser ID: " + user.getUserId());
                System.out.println("Name: " + user.getFullName());
                System.out.println("Email: " + user.getEmail());

                pendingCount++;
            }
        }

        if (pendingCount == 0) {
            System.out.println("No pending administrator accounts.");
            return;
        }

        System.out.print("\nEnter the User ID to approve: ");
        String userId = input.nextLine().trim();

        try {
            auth.approveCoordinatorAdmin(
                    auth.getCurrentUser(), userId);

            System.out.println(
                    "Coordinator/Admin account approved successfully.");

        } catch (RuntimeException e) {
            System.out.println(
                    "Approval failed: " + e.getMessage());
        }
    }

    /**
     * Reads a menu choice within the permitted range.
     */
    private static int readChoice(
            Scanner input,
            int maximum) {

        while (true) {

            String value = input.nextLine().trim();

            try {
                int choice = Integer.parseInt(value);

                if (choice >= 1 && choice <= maximum) {
                    return choice;
                }

            } catch (NumberFormatException e) {
                // Display the validation message below.
            }

            System.out.print(
                    "Invalid choice. Enter a number from 1 to "
                            + maximum + ": ");
        }
    }

    /**
     * Reads a password into a character array.
     */
    private static char[] readPassword(
            Scanner input,
            String prompt) {

        System.out.print(prompt);
        return input.nextLine().toCharArray();
    }
}
