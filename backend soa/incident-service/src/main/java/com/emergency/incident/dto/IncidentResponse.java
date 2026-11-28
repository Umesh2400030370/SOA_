package com.emergency.incident.dto;

import com.emergency.incident.model.Incident;
import com.emergency.incident.model.IncidentStatus;
import com.emergency.incident.model.Priority;
import com.emergency.incident.model.Severity;
import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDateTime;

public class IncidentResponse {
    private Long incidentId;
    private String location;
    private String description;
    private Severity severity;
    private Priority priority;
    private IncidentStatus status;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime createdAt;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime updatedAt;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime resolvedAt;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime closedAt;

    public IncidentResponse() {
    }

    public IncidentResponse(Long incidentId, String location, String description, Severity severity,
                            Priority priority, IncidentStatus status, LocalDateTime createdAt,
                            LocalDateTime updatedAt, LocalDateTime resolvedAt, LocalDateTime closedAt) {
        this.incidentId = incidentId;
        this.location = location;
        this.description = description;
        this.severity = severity;
        this.priority = priority;
        this.status = status;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.resolvedAt = resolvedAt;
        this.closedAt = closedAt;
    }

    public static IncidentResponse fromEntity(Incident incident) {
        if (incident == null) {
            return null;
        }
        return new IncidentResponse(
                incident.getIncidentId(),
                incident.getLocation(),
                incident.getDescription(),
                incident.getSeverity(),
                incident.getPriority(),
                incident.getStatus(),
                incident.getCreatedAt(),
                incident.getUpdatedAt(),
                incident.getResolvedAt(),
                incident.getClosedAt()
        );
    }

    public Long getId() {
        return incidentId;
    }

    public Long getIncidentId() {
        return incidentId;
    }

    public void setIncidentId(Long incidentId) {
        this.incidentId = incidentId;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Severity getSeverity() {
        return severity;
    }

    public void setSeverity(Severity severity) {
        this.severity = severity;
    }

    public Priority getPriority() {
        return priority;
    }

    public void setPriority(Priority priority) {
        this.priority = priority;
    }

    public IncidentStatus getStatus() {
        return status;
    }

    public void setStatus(IncidentStatus status) {
        this.status = status;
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

    public LocalDateTime getResolvedAt() {
        return resolvedAt;
    }

    public void setResolvedAt(LocalDateTime resolvedAt) {
        this.resolvedAt = resolvedAt;
    }

    public LocalDateTime getClosedAt() {
        return closedAt;
    }

    public void setClosedAt(LocalDateTime closedAt) {
        this.closedAt = closedAt;
    }
}
