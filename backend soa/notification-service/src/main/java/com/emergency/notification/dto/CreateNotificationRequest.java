package com.emergency.notification.dto;

import com.emergency.notification.model.NotificationPriority;
import com.emergency.notification.model.NotificationType;

public class CreateNotificationRequest {

    private String recipient;
    private String recipientRole;
    private NotificationType type;
    private String title;
    private String message;
    private NotificationPriority priority;
    private Long relatedIncidentId;
    private Long relatedResourceId;
    private Long relatedResponseId;
    private String correlationId;

    public CreateNotificationRequest() {}

    // Convenience constructor for internal service calls
    public CreateNotificationRequest(String recipient, String recipientRole,
                                     NotificationType type, String title, String message,
                                     NotificationPriority priority) {
        this.recipient = recipient;
        this.recipientRole = recipientRole;
        this.type = type;
        this.title = title;
        this.message = message;
        this.priority = priority;
    }

    // Getters & Setters

    public String getRecipient() { return recipient; }
    public void setRecipient(String recipient) { this.recipient = recipient; }

    public String getRecipientRole() { return recipientRole; }
    public void setRecipientRole(String recipientRole) { this.recipientRole = recipientRole; }

    public NotificationType getType() { return type; }
    public void setType(NotificationType type) { this.type = type; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public NotificationPriority getPriority() { return priority; }
    public void setPriority(NotificationPriority priority) { this.priority = priority; }

    public Long getRelatedIncidentId() { return relatedIncidentId; }
    public void setRelatedIncidentId(Long relatedIncidentId) { this.relatedIncidentId = relatedIncidentId; }

    public Long getRelatedResourceId() { return relatedResourceId; }
    public void setRelatedResourceId(Long relatedResourceId) { this.relatedResourceId = relatedResourceId; }

    public Long getRelatedResponseId() { return relatedResponseId; }
    public void setRelatedResponseId(Long relatedResponseId) { this.relatedResponseId = relatedResponseId; }

    public String getCorrelationId() { return correlationId; }
    public void setCorrelationId(String correlationId) { this.correlationId = correlationId; }
}
