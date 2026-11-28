package com.emergency.response.dto;

public class CreateResponseRequest {
    private Long incidentId;
    private Long resourceId;

    public CreateResponseRequest() {
    }

    public CreateResponseRequest(Long incidentId, Long resourceId) {
        this.incidentId = incidentId;
        this.resourceId = resourceId;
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
}
