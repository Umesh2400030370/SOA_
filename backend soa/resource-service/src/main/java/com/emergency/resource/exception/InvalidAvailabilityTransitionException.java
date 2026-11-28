package com.emergency.resource.exception;

public class InvalidAvailabilityTransitionException extends RuntimeException {

    public InvalidAvailabilityTransitionException(String message) {
        super(message);
    }

    public InvalidAvailabilityTransitionException(String message, Throwable cause) {
        super(message, cause);
    }
}
