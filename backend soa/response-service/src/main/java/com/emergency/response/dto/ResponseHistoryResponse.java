package com.emergency.response.dto;

import com.emergency.response.model.ResponseHistory;
import com.emergency.response.model.ResponseStatus;
import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDateTime;

public class ResponseHistoryResponse {

    private Long id;
    private Long responseId;
    private ResponseStatus oldStatus;
    private ResponseStatus newStatus;
    private String changedBy;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime changedAt;

    private String reason;

    public ResponseHistoryResponse() {
    }

    public ResponseHistoryResponse(Long id, Long responseId, ResponseStatus oldStatus,
                                   ResponseStatus newStatus, String changedBy,
                                   LocalDateTime changedAt, String reason) {
        this.id = id;
        this.responseId = responseId;
        this.oldStatus = oldStatus;
        this.newStatus = newStatus;
        this.changedBy = changedBy;
        this.changedAt = changedAt;
        this.reason = reason;
    }

    public static ResponseHistoryResponse fromEntity(ResponseHistory history) {
        if (history == null) {
            return null;
        }
        return new ResponseHistoryResponse(
                history.getId(),
                history.getResponseId(),
                history.getOldStatus(),
                history.getNewStatus(),
                history.getChangedBy(),
                history.getChangedAt(),
                history.getReason()
        );
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getResponseId() {
        return responseId;
    }

    public void setResponseId(Long responseId) {
        this.responseId = responseId;
    }

    public ResponseStatus getOldStatus() {
        return oldStatus;
    }

    public void setOldStatus(ResponseStatus oldStatus) {
        this.oldStatus = oldStatus;
    }

    public ResponseStatus getNewStatus() {
        return newStatus;
    }

    public void setNewStatus(ResponseStatus newStatus) {
        this.newStatus = newStatus;
    }

    public String getChangedBy() {
        return changedBy;
    }

    public void setChangedBy(String changedBy) {
        this.changedBy = changedBy;
    }

    public LocalDateTime getChangedAt() {
        return changedAt;
    }

    public void setChangedAt(LocalDateTime changedAt) {
        this.changedAt = changedAt;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}
