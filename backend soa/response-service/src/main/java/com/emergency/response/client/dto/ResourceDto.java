package com.emergency.response.client.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDateTime;

public class ResourceDto {
    private Long resourceId;
    private String type;
    private String availability;
    private String location;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime createdAt;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime updatedAt;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime lastDispatchedAt;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime lastAvailableAt;

    public ResourceDto() {
    }

    public ResourceDto(Long resourceId, String type, String availability, String location) {
        this.resourceId = resourceId;
        this.type = type;
        this.availability = availability;
        this.location = location;
    }

    public ResourceDto(Long resourceId, String type, String availability, String location,
                       LocalDateTime createdAt, LocalDateTime updatedAt,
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

    public Long getId() {
        return resourceId;
    }

    public Long getResourceId() {
        return resourceId;
    }

    public void setResourceId(Long resourceId) {
        this.resourceId = resourceId;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getAvailability() {
        return availability;
    }

    public void setAvailability(String availability) {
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
