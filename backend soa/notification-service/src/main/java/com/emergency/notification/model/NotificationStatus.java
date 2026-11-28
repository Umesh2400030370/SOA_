package com.emergency.notification.model;

public enum NotificationStatus {
    PENDING,
    SENT,
    READ,
    FAILED;

    /**
     * Valid transitions:
     * PENDING -> SENT
     * PENDING -> FAILED
     * SENT    -> READ
     * READ is terminal.
     */
    public boolean canTransitionTo(NotificationStatus target) {
        return switch (this) {
            case PENDING -> target == SENT || target == FAILED;
            case SENT    -> target == READ;
            case READ    -> false; // terminal
            case FAILED  -> false; // terminal (must recreate)
        };
    }
}
