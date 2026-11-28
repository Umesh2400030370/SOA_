package com.emergency.response.model;

public enum ResponseStatus {
    ASSIGNED,
    DISPATCHED,
    IN_PROGRESS,
    COMPLETED,
    CANCELLED;

    public boolean canTransitionTo(ResponseStatus nextStatus) {
        if (nextStatus == null || this == nextStatus) {
            return false;
        }
        return switch (this) {
            case ASSIGNED -> nextStatus == DISPATCHED || nextStatus == IN_PROGRESS || nextStatus == CANCELLED;
            case DISPATCHED -> nextStatus == IN_PROGRESS || nextStatus == CANCELLED;
            case IN_PROGRESS -> nextStatus == COMPLETED || nextStatus == CANCELLED;
            case COMPLETED, CANCELLED -> false;
        };
    }

    public boolean isTerminal() {
        return this == COMPLETED || this == CANCELLED;
    }

    public boolean isActive() {
        return this == ASSIGNED || this == DISPATCHED || this == IN_PROGRESS;
    }
}

