package com.emergency.audit.dto;

import com.emergency.audit.model.AuditLog;
import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDateTime;

public class AuditLogResponse {

    private Long id;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime timestamp;

    private String username;
    private String userRole;
    private String action;
    private String serviceName;
    private String entityType;
    private String entityId;
    private String details;
    private String ipAddress;
    private String correlationId;

    public AuditLogResponse() {
    }

    public AuditLogResponse(Long id, LocalDateTime timestamp, String username, String userRole,
                            String action, String serviceName, String entityType, String entityId,
                            String details, String ipAddress, String correlationId) {
        this.id = id;
        this.timestamp = timestamp;
        this.username = username;
        this.userRole = userRole;
        this.action = action;
        this.serviceName = serviceName;
        this.entityType = entityType;
        this.entityId = entityId;
        this.details = details;
        this.ipAddress = ipAddress;
        this.correlationId = correlationId;
    }

    public static AuditLogResponse fromEntity(AuditLog entity) {
        if (entity == null) {
            return null;
        }
        return new AuditLogResponse(
                entity.getId(),
                entity.getTimestamp(),
                entity.getUsername(),
                entity.getUserRole(),
                entity.getAction(),
                entity.getServiceName(),
                entity.getEntityType(),
                entity.getEntityId(),
                entity.getDetails(),
                entity.getIpAddress(),
                entity.getCorrelationId()
        );
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getUserRole() {
        return userRole;
    }

    public void setUserRole(String userRole) {
        this.userRole = userRole;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getServiceName() {
        return serviceName;
    }

    public void setServiceName(String serviceName) {
        this.serviceName = serviceName;
    }

    public String getEntityType() {
        return entityType;
    }

    public void setEntityType(String entityType) {
        this.entityType = entityType;
    }

    public String getEntityId() {
        return entityId;
    }

    public void setEntityId(String entityId) {
        this.entityId = entityId;
    }

    public String getDetails() {
        return details;
    }

    public void setDetails(String details) {
        this.details = details;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public void setIpAddress(String ipAddress) {
        this.ipAddress = ipAddress;
    }

    public String getCorrelationId() {
        return correlationId;
    }

    public void setCorrelationId(String correlationId) {
        this.correlationId = correlationId;
    }
}
