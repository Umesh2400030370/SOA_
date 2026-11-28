package com.emergency.resource.model;

public enum AvailabilityStatus {
    AVAILABLE,
    DISPATCHED,
    MAINTENANCE,
    OFF_DUTY;

    public boolean canTransitionTo(AvailabilityStatus nextStatus) {
        if (nextStatus == null || this == nextStatus) {
            return false;
        }
        return switch (this) {
            case AVAILABLE -> nextStatus == DISPATCHED || nextStatus == MAINTENANCE || nextStatus == OFF_DUTY;
            case DISPATCHED -> nextStatus == AVAILABLE;
            case MAINTENANCE -> nextStatus == AVAILABLE || nextStatus == OFF_DUTY;
            case OFF_DUTY -> nextStatus == AVAILABLE;
        };
    }
}

