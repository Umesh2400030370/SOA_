package com.emergency.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class OtpResendRequest {
    @NotBlank(message = "Identifier (email or phone) is required")
    private String identifier;

    // Optional: could include a requestId to track, but not needed.

    public OtpResendRequest() {}

    public OtpResendRequest(String identifier) {
        this.identifier = identifier;
    }

    public String getIdentifier() {
        return identifier;
    }

    public void setIdentifier(String identifier) {
        this.identifier = identifier;
    }
}
