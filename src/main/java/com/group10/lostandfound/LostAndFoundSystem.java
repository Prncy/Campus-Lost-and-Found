package com.group10.lostandfound;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Application logic for creating, searching, viewing and updating lost/found
 * reports. The Swing interface calls these methods; it does not own the data.
 */
public class LostAndFoundSystem {
    private final CsvStorage storage;
    private final List<Report> reports;

    public LostAndFoundSystem(CsvStorage storage) throws IOException {
        if (storage == null) {
            throw new IllegalArgumentException("CSV storage is required.");
        }
        this.storage = storage;
        this.reports = new ArrayList<>(storage.loadReports());
    }

    public Report reportLostItem(User owner, String itemName, String category,
                                 String colour, String location, String date,
                                 String description) throws IOException {
        return createReport(owner, itemName, category, colour, location, date,
                description, Report.LOST);
    }

    public Report reportFoundItem(User owner, String itemName, String category,
                                  String colour, String location, String date,
                                  String description) throws IOException {
        return createReport(owner, itemName, category, colour, location, date,
                description, Report.FOUND);
    }

    private Report createReport(User owner, String itemName, String category,
                                String colour, String location, String date,
                                String description, String type) throws IOException {
        if (owner == null) {
            throw new SecurityException("You must be logged in to submit a report.");
        }
        Report report = new Report(UUID.randomUUID().toString(), owner.getUserId(),
                itemName, category, colour, location, date, description, type,
                Report.Status.OPEN);
        reports.add(report);
        try {
            storage.saveReports(reports);
        } catch (IOException ex) {
            reports.remove(report);
            throw ex;
        }
        return report;
    }

    public List<Report> getReports() {
        return Collections.unmodifiableList(new ArrayList<>(reports));
    }

    public List<Report> searchReports(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return Collections.emptyList();
        }
        List<Report> matches = new ArrayList<>();
        for (Report report : reports) {
            if (report.matchesKeyword(keyword)) {
                matches.add(report);
            }
        }
        return Collections.unmodifiableList(matches);
    }

    /** Only an approved Coordinator/Admin may change a report's status. */
    public void updateReportStatus(String reportId, Report.Status status,
                                   User actingUser,
                                   AuthenticationService authentication) throws IOException {
        if (authentication == null || !authentication.isApprovedAdmin(actingUser)) {
            throw new SecurityException("Only an approved Coordinator/Admin can update report status.");
        }
        Report target = findReport(reportId);
        if (target == null) {
            throw new IllegalArgumentException("Report not found.");
        }
        Report.Status previous = target.getStatus();
        target.setStatus(status);
        try {
            storage.saveReports(reports);
        } catch (IOException ex) {
            target.setStatus(previous);
            throw ex;
        }
    }

    public Report findReport(String reportId) {
        if (reportId == null) {
            return null;
        }
        for (Report report : reports) {
            if (report.getReportId().equals(reportId)) {
                return report;
            }
        }
        return null;
    }

    public int getReportCount() {
        return reports.size();
    }

    public int getLostReportCount() {
        int count = 0;
        for (Report report : reports) {
            if (Report.LOST.equals(report.getReportType())) {
                count++;
            }
        }
        return count;
    }

    public int getFoundReportCount() {
        int count = 0;
        for (Report report : reports) {
            if (Report.FOUND.equals(report.getReportType())) {
                count++;
            }
        }
        return count;
    }
}
