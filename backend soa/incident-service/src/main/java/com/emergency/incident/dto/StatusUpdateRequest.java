package com.emergency.incident.dto;

import com.emergency.incident.model.IncidentStatus;

public class StatusUpdateRequest {
    private IncidentStatus status;

    public StatusUpdateRequest() {
    }

    public StatusUpdateRequest(IncidentStatus status) {
        this.status = status;
    }

    public IncidentStatus getStatus() {
        return status;
    }

    public void setStatus(IncidentStatus status) {
        this.status = status;
    }
}
