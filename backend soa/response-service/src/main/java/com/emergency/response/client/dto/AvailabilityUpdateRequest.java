package com.emergency.response.client.dto;

public class AvailabilityUpdateRequest {
    private String availability;

    public AvailabilityUpdateRequest() {
    }

    public AvailabilityUpdateRequest(String availability) {
        this.availability = availability;
    }

    public String getAvailability() {
        return availability;
    }

    public void setAvailability(String availability) {
        this.availability = availability;
    }
}
