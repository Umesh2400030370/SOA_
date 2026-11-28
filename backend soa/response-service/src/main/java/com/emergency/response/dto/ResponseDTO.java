package com.emergency.response.dto;

import com.emergency.response.model.Response;
import com.emergency.response.model.ResponseStatus;
import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDateTime;

public class ResponseDTO {
    private Long responseId;
    private Long incidentId;
    private Long resourceId;
    private ResponseStatus responseStatus;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime createdAt;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime updatedAt;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime assignedAt;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime dispatchedAt;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime startedAt;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime completedAt;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime cancelledAt;

    private String assignedBy;

    public ResponseDTO() {
    }

    public ResponseDTO(Long responseId, Long incidentId, Long resourceId, ResponseStatus responseStatus) {
        this.responseId = responseId;
        this.incidentId = incidentId;
        this.resourceId = resourceId;
        this.responseStatus = responseStatus;
    }

    public ResponseDTO(Long responseId, Long incidentId, Long resourceId, ResponseStatus responseStatus,
                       LocalDateTime createdAt, LocalDateTime updatedAt, LocalDateTime assignedAt,
                       LocalDateTime dispatchedAt, LocalDateTime startedAt, LocalDateTime completedAt,
                       LocalDateTime cancelledAt, String assignedBy) {
        this.responseId = responseId;
        this.incidentId = incidentId;
        this.resourceId = resourceId;
        this.responseStatus = responseStatus;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.assignedAt = assignedAt;
        this.dispatchedAt = dispatchedAt;
        this.startedAt = startedAt;
        this.completedAt = completedAt;
        this.cancelledAt = cancelledAt;
        this.assignedBy = assignedBy;
    }

    public static ResponseDTO fromEntity(Response response) {
        if (response == null) {
            return null;
        }
        return new ResponseDTO(
                response.getResponseId(),
                response.getIncidentId(),
                response.getResourceId(),
                response.getResponseStatus(),
                response.getCreatedAt(),
                response.getUpdatedAt(),
                response.getAssignedAt(),
                response.getDispatchedAt(),
                response.getStartedAt(),
                response.getCompletedAt(),
                response.getCancelledAt(),
                response.getAssignedBy()
        );
    }

    public Long getId() {
        return responseId;
    }

    public Long getResponseId() {
        return responseId;
    }

    public void setResponseId(Long responseId) {
        this.responseId = responseId;
    }

    public Long getIncidentId() {
        return incidentId;
    }

    public void setIncidentId(Long incidentId) {
        this.incidentId = incidentId;
    }

    public Long getResourceId() {
        return resourceId;
    }

    public void setResourceId(Long resourceId) {
        this.resourceId = resourceId;
    }

    public ResponseStatus getResponseStatus() {
        return responseStatus;
    }

    public void setResponseStatus(ResponseStatus responseStatus) {
        this.responseStatus = responseStatus;
    }

    public ResponseStatus getStatus() {
        return responseStatus;
    }

    public void setStatus(ResponseStatus status) {
        this.responseStatus = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public LocalDateTime getAssignedAt() {
        return assignedAt;
    }

    public void setAssignedAt(LocalDateTime assignedAt) {
        this.assignedAt = assignedAt;
    }

    public LocalDateTime getDispatchedAt() {
        return dispatchedAt;
    }

    public void setDispatchedAt(LocalDateTime dispatchedAt) {
        this.dispatchedAt = dispatchedAt;
    }

    public LocalDateTime getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(LocalDateTime startedAt) {
        this.startedAt = startedAt;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(LocalDateTime completedAt) {
        this.completedAt = completedAt;
    }

    public LocalDateTime getCancelledAt() {
        return cancelledAt;
    }

    public void setCancelledAt(LocalDateTime cancelledAt) {
        this.cancelledAt = cancelledAt;
    }

    public String getAssignedBy() {
        return assignedBy;
    }

    public void setAssignedBy(String assignedBy) {
        this.assignedBy = assignedBy;
    }
}

