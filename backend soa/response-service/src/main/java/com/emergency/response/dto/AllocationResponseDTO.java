package com.emergency.response.dto;

import com.emergency.response.model.ResponseStatus;

public class AllocationResponseDTO {
    private Long incidentId;
    private Long resourceId;
    private String resourceType;
    private String location;
    private Long responseId;
    private ResponseStatus responseStatus;
    private String message;

    public AllocationResponseDTO() {
    }

    public AllocationResponseDTO(Long incidentId, Long resourceId, String resourceType, String location,
                                 Long responseId, ResponseStatus responseStatus, String message) {
        this.incidentId = incidentId;
        this.resourceId = resourceId;
        this.resourceType = resourceType;
        this.location = location;
        this.responseId = responseId;
        this.responseStatus = responseStatus;
        this.message = message;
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

    public String getResourceType() {
        return resourceType;
    }

    public void setResourceType(String resourceType) {
        this.resourceType = resourceType;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public Long getResponseId() {
        return responseId;
    }

    public void setResponseId(Long responseId) {
        this.responseId = responseId;
    }

    public ResponseStatus getResponseStatus() {
        return responseStatus;
    }

    public void setResponseStatus(ResponseStatus responseStatus) {
        this.responseStatus = responseStatus;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
