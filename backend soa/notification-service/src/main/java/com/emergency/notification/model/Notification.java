package com.emergency.notification.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "notifications", indexes = {
        @Index(name = "idx_notif_recipient",          columnList = "recipient"),
        @Index(name = "idx_notif_status",             columnList = "status"),
        @Index(name = "idx_notif_type",               columnList = "type"),
        @Index(name = "idx_notif_priority",           columnList = "priority"),
        @Index(name = "idx_notif_created_at",         columnList = "created_at"),
        @Index(name = "idx_notif_related_incident",   columnList = "related_incident_id"),
        @Index(name = "idx_notif_related_response",   columnList = "related_response_id")
})
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Username of the intended recipient. */
    @Column(nullable = false)
    private String recipient;

    /** Role of the recipient at creation time (informational). */
    @Column(name = "recipient_role", nullable = false)
    private String recipientRole;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NotificationType type;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String message;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NotificationPriority priority;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NotificationStatus status = NotificationStatus.PENDING;

    @Column(name = "related_incident_id")
    private Long relatedIncidentId;

    @Column(name = "related_resource_id")
    private Long relatedResourceId;

    @Column(name = "related_response_id")
    private Long relatedResponseId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "sent_at")
    private LocalDateTime sentAt;

    @Column(name = "read_at")
    private LocalDateTime readAt;

    /** Optional correlation ID for traceability across services. */
    @Column(name = "correlation_id")
    private String correlationId;

    public Notification() {}

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        if (status == null) {
            status = NotificationStatus.PENDING;
        }
    }

    // -------------------------------------------------------------------------
    // Getters & Setters
    // -------------------------------------------------------------------------

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getRecipient() {
        return recipient;
    }

    public void setRecipient(String recipient) {
        this.recipient = recipient;
    }

    public String getRecipientRole() {
        return recipientRole;
    }

    public void setRecipientRole(String recipientRole) {
        this.recipientRole = recipientRole;
    }

    public NotificationType getType() {
        return type;
    }

    public void setType(NotificationType type) {
        this.type = type;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public NotificationPriority getPriority() {
        return priority;
    }

    public void setPriority(NotificationPriority priority) {
        this.priority = priority;
    }

    public NotificationStatus getStatus() {
        return status;
    }

    public void setStatus(NotificationStatus status) {
        this.status = status;
    }

    public Long getRelatedIncidentId() {
        return relatedIncidentId;
    }

    public void setRelatedIncidentId(Long relatedIncidentId) {
        this.relatedIncidentId = relatedIncidentId;
    }

    public Long getRelatedResourceId() {
        return relatedResourceId;
    }

    public void setRelatedResourceId(Long relatedResourceId) {
        this.relatedResourceId = relatedResourceId;
    }

    public Long getRelatedResponseId() {
        return relatedResponseId;
    }

    public void setRelatedResponseId(Long relatedResponseId) {
        this.relatedResponseId = relatedResponseId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getSentAt() {
        return sentAt;
    }

    public void setSentAt(LocalDateTime sentAt) {
        this.sentAt = sentAt;
    }

    public LocalDateTime getReadAt() {
        return readAt;
    }

    public void setReadAt(LocalDateTime readAt) {
        this.readAt = readAt;
    }

    public String getCorrelationId() {
        return correlationId;
    }

    public void setCorrelationId(String correlationId) {
        this.correlationId = correlationId;
    }
}
