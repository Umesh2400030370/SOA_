package com.emergency.response.client.dto;

public class IncidentDto {
    private Long incidentId;
    private String location;
    private String description;
    private String severity;
    private String priority;
    private String status;

    public IncidentDto() {
    }

    public IncidentDto(Long incidentId, String location, String description, String severity, String status) {
        this.incidentId = incidentId;
        this.location = location;
        this.description = description;
        this.severity = severity;
        this.status = status;
    }

    public IncidentDto(Long incidentId, String location, String description, String severity, String priority, String status) {
        this.incidentId = incidentId;
        this.location = location;
        this.description = description;
        this.severity = severity;
        this.priority = priority;
        this.status = status;
    }

    public Long getIncidentId() {
        return incidentId;
    }

    public Long getId() {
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

    public String getSeverity() {
        return severity;
    }

    public void setSeverity(String severity) {
        this.severity = severity;
    }

    public String getPriority() {
        return priority;
    }

    public void setPriority(String priority) {
        this.priority = priority;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
