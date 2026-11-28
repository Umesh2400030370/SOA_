package com.emergency.resource.dto;

import com.emergency.resource.model.AvailabilityStatus;
import com.emergency.resource.model.Resource;
import com.emergency.resource.model.ResourceType;
import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDateTime;

public class ResourceResponse {
    private Long resourceId;
    private ResourceType type;
    private AvailabilityStatus availability;
    private String location;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime createdAt;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime updatedAt;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime lastDispatchedAt;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime lastAvailableAt;

    public ResourceResponse() {
    }

    public ResourceResponse(Long resourceId, ResourceType type, AvailabilityStatus availability,
                            String location, LocalDateTime createdAt, LocalDateTime updatedAt,
                            LocalDateTime lastDispatchedAt, LocalDateTime lastAvailableAt) {
        this.resourceId = resourceId;
        this.type = type;
        this.availability = availability;
        this.location = location;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.lastDispatchedAt = lastDispatchedAt;
        this.lastAvailableAt = lastAvailableAt;
    }

    public ResourceResponse(Long resourceId, ResourceType type, AvailabilityStatus availability, String location) {
        this.resourceId = resourceId;
        this.type = type;
        this.availability = availability;
        this.location = location;
    }

    public static ResourceResponse fromEntity(Resource resource) {
        if (resource == null) {
            return null;
        }
        return new ResourceResponse(
                resource.getResourceId(),
                resource.getType(),
                resource.getAvailability(),
                resource.getLocation(),
                resource.getCreatedAt(),
                resource.getUpdatedAt(),
                resource.getLastDispatchedAt(),
                resource.getLastAvailableAt()
        );
    }

    public Long getId() {
        return resourceId;
    }

    public Long getResourceId() {
        return resourceId;
    }

    public void setResourceId(Long resourceId) {
        this.resourceId = resourceId;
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

    public LocalDateTime getLastDispatchedAt() {
        return lastDispatchedAt;
    }

    public void setLastDispatchedAt(LocalDateTime lastDispatchedAt) {
        this.lastDispatchedAt = lastDispatchedAt;
    }

    public LocalDateTime getLastAvailableAt() {
        return lastAvailableAt;
    }

    public void setLastAvailableAt(LocalDateTime lastAvailableAt) {
        this.lastAvailableAt = lastAvailableAt;
    }
}

