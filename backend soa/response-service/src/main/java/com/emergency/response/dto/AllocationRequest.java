package com.emergency.response.dto;

public class AllocationRequest {
    private String preferredResourceType;
    private String location;

    public AllocationRequest() {
    }

    public AllocationRequest(String preferredResourceType, String location) {
        this.preferredResourceType = preferredResourceType;
        this.location = location;
    }

    public String getPreferredResourceType() {
        return preferredResourceType;
    }

    public void setPreferredResourceType(String preferredResourceType) {
        this.preferredResourceType = preferredResourceType;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }
}
