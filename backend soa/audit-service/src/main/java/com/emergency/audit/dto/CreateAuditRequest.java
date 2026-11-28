package com.emergency.audit.dto;

public class CreateAuditRequest {

    private String username;
    private String userRole;
    private String action;
    private String serviceName;
    private String entityType;
    private String entityId;
    private String details;
    private String ipAddress;
    private String correlationId;

    public CreateAuditRequest() {
    }

    public CreateAuditRequest(String action, String serviceName, String entityType, String entityId, String details) {
        this.action = action;
        this.serviceName = serviceName;
        this.entityType = entityType;
        this.entityId = entityId;
        this.details = details;
    }

    public CreateAuditRequest(String username, String userRole, String action, String serviceName,
                              String entityType, String entityId, String details, String ipAddress, String correlationId) {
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
