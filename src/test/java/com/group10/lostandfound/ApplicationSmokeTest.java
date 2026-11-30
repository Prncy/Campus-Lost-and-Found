package com.group10.lostandfound;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Small dependency-free smoke tests for authentication and CSV persistence. */
public class ApplicationSmokeTest {
    public static void main(String[] args) throws Exception {
        Path directory = Files.createTempDirectory("campus-lost-found-test");
        CsvStorage storage = new CsvStorage(
                directory.resolve("users.csv"), directory.resolve("reports.csv"));
        List<User> users = storage.loadUsers();
        AuthenticationService auth = new AuthenticationService(users, storage::saveUsers);

        expectFailure(() -> auth.register("Early Admin", "early@example.com",
                "password123", User.Role.COORDINATOR_ADMIN),
                "An admin request must not replace initial setup.");

        User firstAdmin = auth.createInitialCoordinator(
                "First Admin", "admin@example.com", "adminpass123");
        check(firstAdmin.isApproved(), "Initial administrator must be approved.");
        check(auth.hasApprovedCoordinator(), "Approved administrator should be detected.");

        User student = auth.register("Test Student", "student@example.com",
                "studentpass123", User.Role.STUDENT);
        check(student.isApproved(), "Student should be approved automatically.");
        check(auth.login("student@example.com", "studentpass123") != null,
                "Student should be able to sign in.");

        User pendingAdmin = auth.register("Second Admin", "second@example.com",
                "secondpass123", User.Role.COORDINATOR_ADMIN);
        check(!pendingAdmin.isApproved(), "Additional administrator should be pending.");
        check(auth.login("second@example.com", "secondpass123") == null,
                "Pending administrator must not sign in.");
        check(auth.isPendingCoordinator("second@example.com"),
                "Pending administrator state should be detectable.");

        auth.logout();
        check(auth.login("admin@example.com", "adminpass123") != null,
                "Initial administrator should be able to sign in.");
        auth.approveCoordinator(pendingAdmin.getUserId(), firstAdmin);
        check(pendingAdmin.isApproved(), "Administrator should be approved.");

        List<User> reloadedUsers = storage.loadUsers();
        AuthenticationService reloadedAuth =
                new AuthenticationService(reloadedUsers, storage::saveUsers);
        check(reloadedAuth.login("second@example.com", "secondpass123") != null,
                "Approved administrator should sign in after reload.");

        LostAndFoundSystem system = new LostAndFoundSystem(storage);
        User reloadedStudent = reloadedAuth.findByEmail("student@example.com");
        Report report = system.reportLostItem(reloadedStudent, "Notebook",
                "Stationery", "Blue", "Library", "30 Nov 2026",
                "Blue notebook with a black cover.");
        check(system.getReportCount() == 1, "Report should be added.");
        check(system.searchReports("notebook").size() == 1,
                "Keyword search should find the report.");

        system.updateReportStatus(report.getReportId(), Report.Status.CLAIMED,
                reloadedAuth.findByEmail("second@example.com"), reloadedAuth);
        LostAndFoundSystem reloadedSystem = new LostAndFoundSystem(storage);
        check(reloadedSystem.getReportCount() == 1,
                "Report should survive application reload.");
        check(reloadedSystem.findReport(report.getReportId()).getStatus()
                        == Report.Status.CLAIMED,
                "Updated report status should survive reload.");

        System.out.println("All Campus Lost and Found smoke tests passed.");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static void expectFailure(CheckedAction action, String message) throws Exception {
        try {
            action.run();
        } catch (IllegalArgumentException | IllegalStateException expected) {
            return;
        }
        throw new AssertionError(message);
    }

    @FunctionalInterface
    private interface CheckedAction {
        void run() throws Exception;
    }
}
