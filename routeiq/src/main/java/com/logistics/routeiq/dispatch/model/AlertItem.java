package com.logistics.routeiq.dispatch.model;

/**
 * Representation of an operational alert on the admin dashboard.
 */
public class AlertItem {
    private String id;
    private String title;
    private String description;
    private String severity; // "CRITICAL", "WARNING", "INFO"
    private String timestamp;

    public AlertItem() {}

    public AlertItem(String id, String title, String description, String severity, String timestamp) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.severity = severity;
        this.timestamp = timestamp;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }

    public String getTimestamp() { return timestamp; }
    public void setTimestamp(String timestamp) { this.timestamp = timestamp; }
}
