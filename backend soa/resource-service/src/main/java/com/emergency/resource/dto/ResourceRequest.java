package com.emergency.resource.dto;

import com.emergency.resource.model.AvailabilityStatus;
import com.emergency.resource.model.ResourceType;

public class ResourceRequest {
    private ResourceType type;
    private AvailabilityStatus availability;
    private String location;

    public ResourceRequest() {
    }

    public ResourceRequest(ResourceType type, String location) {
        this.type = type;
        this.location = location;
        this.availability = AvailabilityStatus.AVAILABLE;
    }

    public ResourceRequest(ResourceType type, AvailabilityStatus availability, String location) {
        this.type = type;
        this.availability = availability;
        this.location = location;
    }

    public ResourceType getType() {
        return type;
    }

    public void setType(ResourceType type) {
        this.type = type;
    }

    public AvailabilityStatus getAvailability() {
        return availability;
    }

    public void setAvailability(AvailabilityStatus availability) {
        this.availability = availability;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }
}
