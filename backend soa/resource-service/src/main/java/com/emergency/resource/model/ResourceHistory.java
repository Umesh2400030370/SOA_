package com.emergency.resource.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "resource_history", indexes = {
        @Index(name = "idx_resource_history_resource_id", columnList = "resource_id"),
        @Index(name = "idx_resource_history_changed_at", columnList = "changed_at")
})
public class ResourceHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "resource_id", nullable = false)
    private Long resourceId;

    @Enumerated(EnumType.STRING)
    @Column(name = "old_availability")
    private AvailabilityStatus oldAvailability;

    @Enumerated(EnumType.STRING)
    @Column(name = "new_availability", nullable = false)
    private AvailabilityStatus newAvailability;

    @Column(name = "changed_by")
    private String changedBy;

    @Column(name = "changed_at", nullable = false)
    private LocalDateTime changedAt = LocalDateTime.now();

    @Column(name = "reason")
    private String reason;

    public ResourceHistory() {
        this.changedAt = LocalDateTime.now();
    }

    public ResourceHistory(Long resourceId, AvailabilityStatus oldAvailability,
                           AvailabilityStatus newAvailability, String changedBy, String reason) {
        this.resourceId = resourceId;
        this.oldAvailability = oldAvailability;
        this.newAvailability = newAvailability;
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

    public Long getResourceId() {
        return resourceId;
    }

    public void setResourceId(Long resourceId) {
        this.resourceId = resourceId;
    }

    public AvailabilityStatus getOldAvailability() {
        return oldAvailability;
    }

    public void setOldAvailability(AvailabilityStatus oldAvailability) {
        this.oldAvailability = oldAvailability;
    }

    public AvailabilityStatus getNewAvailability() {
        return newAvailability;
    }

    public void setNewAvailability(AvailabilityStatus newAvailability) {
        this.newAvailability = newAvailability;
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
