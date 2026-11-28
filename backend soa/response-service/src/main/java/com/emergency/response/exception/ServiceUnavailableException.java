package com.emergency.response.exception;

/**
 * Thrown when a critical downstream service is unavailable.
 * Maps to HTTP 503 Service Unavailable via GlobalExceptionHandler.
 */
public class ServiceUnavailableException extends RuntimeException {

    public ServiceUnavailableException(String message) {
        super(message);
    }

    public ServiceUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
