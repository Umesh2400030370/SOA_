package com.emergency.resource.dto;

import com.emergency.resource.model.AvailabilityStatus;
import com.emergency.resource.model.ResourceHistory;
import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDateTime;

public class ResourceHistoryResponse {

    private Long id;
    private Long resourceId;
    private AvailabilityStatus oldAvailability;
    private AvailabilityStatus newAvailability;
    private String changedBy;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime changedAt;

    private String reason;

    public ResourceHistoryResponse() {
    }

    public ResourceHistoryResponse(Long id, Long resourceId, AvailabilityStatus oldAvailability,
                                   AvailabilityStatus newAvailability, String changedBy,
                                   LocalDateTime changedAt, String reason) {
        this.id = id;
        this.resourceId = resourceId;
        this.oldAvailability = oldAvailability;
        this.newAvailability = newAvailability;
        this.changedBy = changedBy;
        this.changedAt = changedAt;
        this.reason = reason;
    }

    public static ResourceHistoryResponse fromEntity(ResourceHistory history) {
        if (history == null) {
            return null;
        }
        return new ResourceHistoryResponse(
                history.getId(),
                history.getResourceId(),
                history.getOldAvailability(),
                history.getNewAvailability(),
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

    public Long getResourceId() {
        return resourceId;
    }

    public void setResourceId(Long resourceId) {
        this.resourceId = resourceId;
    }

    public AvailabilityStatus getOldAvailability() {
        return oldAvailability;
    }

    public void setOldAvailability(AvailabilityStatus oldAvailability) {
        this.oldAvailability = oldAvailability;
    }

    public AvailabilityStatus getNewAvailability() {
        return newAvailability;
    }

    public void setNewAvailability(AvailabilityStatus newAvailability) {
        this.newAvailability = newAvailability;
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
