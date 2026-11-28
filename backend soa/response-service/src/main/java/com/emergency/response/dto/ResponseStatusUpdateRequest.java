package com.emergency.response.dto;

import com.emergency.response.model.ResponseStatus;
import com.fasterxml.jackson.annotation.JsonAlias;

public class ResponseStatusUpdateRequest {
    @JsonAlias({"status", "responseStatus"})
    private ResponseStatus status;
    private String reason;

    public ResponseStatusUpdateRequest() {
    }

    public ResponseStatusUpdateRequest(ResponseStatus status) {
        this.status = status;
    }

    public ResponseStatusUpdateRequest(ResponseStatus status, String reason) {
        this.status = status;
        this.reason = reason;
    }

    public ResponseStatus getStatus() {
        return status;
    }

    public void setStatus(ResponseStatus status) {
        this.status = status;
    }

    public ResponseStatus getResponseStatus() {
        return status;
    }

    public void setResponseStatus(ResponseStatus status) {
        this.status = status;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}
