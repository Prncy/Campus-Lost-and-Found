package com.group10.lostandfound;

import java.util.ArrayList;
import java.util.Scanner;

/**
 * Manages report creation and the shared report collection.
 * Searching and viewing are delegated to ReportSearchView.
 */
public class LostAndFoundSystem {

    private final Scanner input;
    private final ArrayList<Report> reports;
    private final ReportSearchView reportSearchView;

    public LostAndFoundSystem(Scanner input) {
        this.input = input;
        this.reports = new ArrayList<>();

        // Both classes use the same report collection and scanner.
        this.reportSearchView = new ReportSearchView(reports, input);
    }

    public void reportLostItem() {
        createReport(Report.LOST);
    }

    public void reportFoundItem() {
        createReport(Report.FOUND);
    }

    /** Collects report details and stores one Report object. */
    private void createReport(String reportType) {
        System.out.println();
        System.out.println("===== REPORT " + reportType + " ITEM =====");

        String itemName = readRequired("Item name: ");
        String category = readRequired("Category: ");
        String colour = readRequired("Colour: ");

        String locationPrompt = Report.LOST.equals(reportType)
                ? "Where did you lose the item? "
                : "Where did you find the item? ";
        String location = readRequired(locationPrompt);

        String datePrompt = Report.LOST.equals(reportType)
                ? "Date lost: "
                : "Date found: ";
        String date = readRequired(datePrompt);

        String description = readRequired("Description: ");

        Report report = new Report(
                itemName, category, colour, location,
                date, description, reportType
        );

        reports.add(report);

        System.out.println();
        System.out.println(reportType + " item report recorded successfully.");
        report.displayReport();
    }

    /** Reads a non-empty value. */
    private String readRequired(String prompt) {
        String value;

        do {
            System.out.print(prompt);
            value = input.nextLine().trim();

            if (value.isEmpty()) {
                System.out.println(
                        "This field cannot be empty. Please try again."
                );
            }
        } while (value.isEmpty());

        return value;
    }

    /** Delegates searching to ReportSearchView. */
    public void searchReports() {
        reportSearchView.searchReports();
    }

    /** Delegates viewing to ReportSearchView. */
    public void viewReports() {
        reportSearchView.viewReports();
    }

    public int getReportCount() {
        return reports.size();
    }
}
