package com.group10.lostandfound;

/** Represents a lost or found item report and its owner/status. */
public class Report {
    public static final String LOST = "LOST";
    public static final String FOUND = "FOUND";
    public enum Status { OPEN, CLAIMED, RETURNED, CLOSED }

    private final String reportId, ownerUserId, itemName, category, colour;
    private final String location, date, description, reportType;
    private Status status;

    public Report(String reportId, String ownerUserId, String itemName, String category,
                  String colour, String location, String date, String description,
                  String reportType, Status status) {
        if (blank(reportId) || blank(ownerUserId) || blank(itemName) || blank(category)
                || blank(colour) || blank(location) || blank(date) || blank(description))
            throw new IllegalArgumentException("Report fields cannot be empty.");
        if (!LOST.equalsIgnoreCase(reportType) && !FOUND.equalsIgnoreCase(reportType))
            throw new IllegalArgumentException("Report type must be LOST or FOUND.");
        this.reportId = reportId;
        this.ownerUserId = ownerUserId;
        this.itemName = itemName;
        this.category = category;
        this.colour = colour;
        this.location = location;
        this.date = date;
        this.description = description;
        this.reportType = reportType.toUpperCase();
        this.status = status == null ? Status.OPEN : status;
    }

    public boolean matchesKeyword(String keyword) {
        if (blank(keyword)) return false;
        String q = keyword.trim().toLowerCase();
        return has(reportId,q) || has(ownerUserId,q) || has(itemName,q) || has(category,q)
                || has(colour,q) || has(location,q) || has(date,q) || has(description,q)
                || has(reportType,q) || has(status.name(),q);
    }
    private static boolean has(String value, String q) { return value.toLowerCase().contains(q); }
    private static boolean blank(String s) { return s == null || s.trim().isEmpty(); }
    public void setStatus(Status status) { if (status == null) throw new IllegalArgumentException("Status is required."); this.status = status; }
    public String getReportId(){return reportId;} public String getOwnerUserId(){return ownerUserId;}
    public String getItemName(){return itemName;} public String getCategory(){return category;}
    public String getColour(){return colour;} public String getLocation(){return location;}
    public String getDate(){return date;} public String getDescription(){return description;}
    public String getReportType(){return reportType;} public Status getStatus(){return status;}

    public void displayReport(String ownerName) {
        System.out.println("----------------------------------------");
        System.out.println("Report ID: " + reportId);
        System.out.println("Report type: " + reportType);
        System.out.println("Item name: " + itemName);
        System.out.println("Category: " + category);
        System.out.println("Colour: " + colour);
        System.out.println("Location: " + location);
        System.out.println("Date: " + date);
        System.out.println("Description: " + description);
        System.out.println("Submitted by: " + ownerName + " (User ID: " + ownerUserId + ")");
        System.out.println("Status: " + status);
        System.out.println("----------------------------------------");
    }
}
