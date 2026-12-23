package com.kaamconnect.entity;

public enum BookingStatus {
    PENDING("Pending Approval", "warning"),
    ACCEPTED("Accepted", "info"),
    REJECTED("Rejected", "danger"),
    CONFIRMED("Confirmed", "primary"),
    IN_PROGRESS("In Progress", "orange"),
    COMPLETED("Completed", "success"),
    CANCELLED("Cancelled", "secondary");

    private final String label;
    private final String badge;

    BookingStatus(String label, String badge) {
        this.label = label;
        this.badge = badge;
    }

    public String getLabel() {
        return label;
    }

    public String getBadge() {
        return badge;
    }
}
