package com.emergency.resource.client.dto;

public class CreateNotificationRequest {

    private String recipient;
    private String recipientRole;
    private String type;
    private String title;
    private String message;
    private String priority;
    private Long relatedIncidentId;
    private Long relatedResourceId;
    private Long relatedResponseId;
    private String correlationId;

    public CreateNotificationRequest() {}

    public CreateNotificationRequest(String recipient, String recipientRole,
                                     String type, String title, String message,
                                     String priority) {
        this.recipient = recipient;
        this.recipientRole = recipientRole;
        this.type = type;
        this.title = title;
        this.message = message;
        this.priority = priority;
    }

    public String getRecipient() { return recipient; }
    public void setRecipient(String recipient) { this.recipient = recipient; }

    public String getRecipientRole() { return recipientRole; }
    public void setRecipientRole(String recipientRole) { this.recipientRole = recipientRole; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }

    public Long getRelatedIncidentId() { return relatedIncidentId; }
    public void setRelatedIncidentId(Long relatedIncidentId) { this.relatedIncidentId = relatedIncidentId; }

    public Long getRelatedResourceId() { return relatedResourceId; }
    public void setRelatedResourceId(Long relatedResourceId) { this.relatedResourceId = relatedResourceId; }

    public Long getRelatedResponseId() { return relatedResponseId; }
    public void setRelatedResponseId(Long relatedResponseId) { this.relatedResponseId = relatedResponseId; }

    public String getCorrelationId() { return correlationId; }
    public void setCorrelationId(String correlationId) { this.correlationId = correlationId; }
}
