package com.logistics.routeiq.dispatch.model;

/**
 * Representation of a recent dispatch activity event on the admin dashboard.
 */
public class ActivityItem {
    private String time;
    private String event;
    private String details;

    public ActivityItem() {}

    public ActivityItem(String time, String event, String details) {
        this.time = time;
        this.event = event;
        this.details = details;
    }

    public String getTime() { return time; }
    public void setTime(String time) { this.time = time; }

    public String getEvent() { return event; }
    public void setEvent(String event) { this.event = event; }

    public String getDetails() { return details; }
    public void setDetails(String details) { this.details = details; }
}
