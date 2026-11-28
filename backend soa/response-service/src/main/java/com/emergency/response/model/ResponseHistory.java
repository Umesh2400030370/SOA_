package com.emergency.response.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "response_history", indexes = {
        @Index(name = "idx_response_history_response_id", columnList = "response_id"),
        @Index(name = "idx_response_history_changed_at", columnList = "changed_at")
})
public class ResponseHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "response_id", nullable = false)
    private Long responseId;

    @Enumerated(EnumType.STRING)
    @Column(name = "old_status")
    private ResponseStatus oldStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "new_status", nullable = false)
    private ResponseStatus newStatus;

    @Column(name = "changed_by")
    private String changedBy;

    @Column(name = "changed_at", nullable = false)
    private LocalDateTime changedAt = LocalDateTime.now();

    @Column(name = "reason")
    private String reason;

    public ResponseHistory() {
        this.changedAt = LocalDateTime.now();
    }

    public ResponseHistory(Long responseId, ResponseStatus oldStatus, ResponseStatus newStatus,
                           String changedBy, String reason) {
        this.responseId = responseId;
        this.oldStatus = oldStatus;
        this.newStatus = newStatus;
        this.changedBy = changedBy;
        this.reason = reason;
        this.changedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getResponseId() {
        return responseId;
    }

    public void setResponseId(Long responseId) {
        this.responseId = responseId;
    }

    public ResponseStatus getOldStatus() {
        return oldStatus;
    }

    public void setOldStatus(ResponseStatus oldStatus) {
        this.oldStatus = oldStatus;
    }

    public ResponseStatus getNewStatus() {
        return newStatus;
    }

    public void setNewStatus(ResponseStatus newStatus) {
        this.newStatus = newStatus;
    }

    public String getChangedBy() {
        return changedBy;
    }

    public void setChangedBy(String changedBy) {
        this.changedBy = changedBy;
    }

    public LocalDateTime getChangedAt() {
        return changedAt;
    }

    public void setChangedAt(LocalDateTime changedAt) {
        this.changedAt = changedAt;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}
