package com.emergency.incident.model;

public enum IncidentStatus {
    REPORTED,
    VERIFIED,
    ACTIVE,
    RESOLVED,
    CLOSED,
    @Deprecated
    IN_PROGRESS;

    public boolean canTransitionTo(IncidentStatus nextStatus) {
        if (nextStatus == null || this == nextStatus) {
            return false;
        }

        return switch (this) {
            case REPORTED -> nextStatus == VERIFIED || nextStatus == CLOSED;
            case VERIFIED -> nextStatus == ACTIVE || nextStatus == CLOSED;
            case ACTIVE -> nextStatus == RESOLVED || nextStatus == CLOSED;
            case RESOLVED -> nextStatus == CLOSED;
            case CLOSED -> false;
            case IN_PROGRESS -> nextStatus == RESOLVED || nextStatus == CLOSED || nextStatus == ACTIVE;
        };
    }
}
