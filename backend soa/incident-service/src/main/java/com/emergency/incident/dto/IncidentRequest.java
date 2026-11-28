package com.emergency.incident.dto;

import com.emergency.incident.model.IncidentStatus;
import com.emergency.incident.model.Priority;
import com.emergency.incident.model.Severity;

public class IncidentRequest {

    private String location;
    private String description;
    private Severity severity;
    private Priority priority = Priority.MEDIUM;
    private IncidentStatus status;

    public IncidentRequest() {
    }

    public IncidentRequest(String location, String description, Severity severity, IncidentStatus status) {
        this.location = location;
        this.description = description;
        this.severity = severity;
        this.status = status;
        this.priority = Priority.MEDIUM;
    }

    public IncidentRequest(String location, String description, Severity severity, Priority priority) {
        this.location = location;
        this.description = description;
        this.severity = severity;
        this.priority = priority;
    }

    public IncidentRequest(String location, String description, Severity severity, Priority priority, IncidentStatus status) {
        this.location = location;
        this.description = description;
        this.severity = severity;
        this.priority = priority;
        this.status = status;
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
}
