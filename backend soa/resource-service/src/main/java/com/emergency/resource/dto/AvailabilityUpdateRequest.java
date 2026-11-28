package com.emergency.resource.dto;

import com.emergency.resource.model.AvailabilityStatus;

public class AvailabilityUpdateRequest {
    private AvailabilityStatus availability;

    public AvailabilityUpdateRequest() {
    }

    public AvailabilityUpdateRequest(AvailabilityStatus availability) {
        this.availability = availability;
    }

    public AvailabilityStatus getAvailability() {
        return availability;
    }

    public void setAvailability(AvailabilityStatus availability) {
        this.availability = availability;
    }
}
