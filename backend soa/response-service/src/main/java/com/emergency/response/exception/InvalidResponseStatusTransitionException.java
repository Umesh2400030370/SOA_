package com.emergency.response.exception;

public class InvalidResponseStatusTransitionException extends RuntimeException {

    public InvalidResponseStatusTransitionException(String message) {
        super(message);
    }

    public InvalidResponseStatusTransitionException(String message, Throwable cause) {
        super(message, cause);
    }
}
