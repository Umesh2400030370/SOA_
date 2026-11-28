package com.emergency.incident.dto;

import com.emergency.incident.model.IncidentHistory;
import com.emergency.incident.model.IncidentStatus;
import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDateTime;

public class IncidentHistoryResponse {

    private Long id;
    private Long incidentId;
    private IncidentStatus oldStatus;
    private IncidentStatus newStatus;
    private String changedBy;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime changedAt;

    public IncidentHistoryResponse() {
    }

    public IncidentHistoryResponse(Long id, Long incidentId, IncidentStatus oldStatus, IncidentStatus newStatus, String changedBy, LocalDateTime changedAt) {
        this.id = id;
        this.incidentId = incidentId;
        this.oldStatus = oldStatus;
        this.newStatus = newStatus;
        this.changedBy = changedBy;
        this.changedAt = changedAt;
    }

    public static IncidentHistoryResponse fromEntity(IncidentHistory history) {
        return new IncidentHistoryResponse(
                history.getId(),
                history.getIncidentId(),
                history.getOldStatus(),
                history.getNewStatus(),
                history.getChangedBy(),
                history.getChangedAt()
        );
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getIncidentId() {
        return incidentId;
    }

    public void setIncidentId(Long incidentId) {
        this.incidentId = incidentId;
    }

    public IncidentStatus getOldStatus() {
        return oldStatus;
    }

    public void setOldStatus(IncidentStatus oldStatus) {
        this.oldStatus = oldStatus;
    }

    public IncidentStatus getNewStatus() {
        return newStatus;
    }

    public void setNewStatus(IncidentStatus newStatus) {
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
}
