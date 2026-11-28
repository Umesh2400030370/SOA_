package com.emergency.notification.service;

import com.emergency.notification.dto.CreateNotificationRequest;
import com.emergency.notification.dto.NotificationResponse;
import com.emergency.notification.exception.AccessForbiddenException;
import com.emergency.notification.exception.InvalidStatusTransitionException;
import com.emergency.notification.exception.ResourceNotFoundException;
import com.emergency.notification.model.Notification;
import com.emergency.notification.model.NotificationPriority;
import com.emergency.notification.model.NotificationStatus;
import com.emergency.notification.model.NotificationType;
import com.emergency.notification.repository.NotificationRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
public class NotificationService {

    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    /**
     * Create a notification. Sets initial status to PENDING and sentAt to now (simulated delivery).
     */
    public NotificationResponse createNotification(CreateNotificationRequest request, String correlationId) {
        validateCreateRequest(request);

        Notification notification = new Notification();
        notification.setRecipient(request.getRecipient().trim());
        notification.setRecipientRole(resolveRecipientRole(request.getRecipientRole()));
        notification.setType(request.getType());
        notification.setTitle(request.getTitle().trim());
        notification.setMessage(request.getMessage().trim());
        notification.setPriority(request.getPriority());
        notification.setStatus(NotificationStatus.PENDING);
        notification.setRelatedIncidentId(request.getRelatedIncidentId());
        notification.setRelatedResourceId(request.getRelatedResourceId());
        notification.setRelatedResponseId(request.getRelatedResponseId());
        notification.setCreatedAt(LocalDateTime.now());

        // Resolve correlation ID
        String corrId = (request.getCorrelationId() != null && !request.getCorrelationId().trim().isEmpty())
                ? request.getCorrelationId().trim()
                : (correlationId != null ? correlationId : null);
        notification.setCorrelationId(corrId);

        Notification saved = notificationRepository.save(notification);

        // Immediately transition to SENT (simulated delivery -- no actual email/SMS yet)
        saved.setStatus(NotificationStatus.SENT);
        saved.setSentAt(LocalDateTime.now());
        saved = notificationRepository.save(saved);

        return NotificationResponse.fromEntity(saved);
    }

    /**
     * Retrieve notifications with pagination, sorting, and filtering.
     * Non-ADMIN users only see their own notifications.
     */
    @Transactional(readOnly = true)
    public Page<NotificationResponse> getNotifications(String recipientFilter,
                                                        NotificationType typeFilter,
                                                        NotificationPriority priorityFilter,
                                                        NotificationStatus statusFilter,
                                                        Long relatedIncidentIdFilter,
                                                        Long relatedResponseIdFilter,
                                                        LocalDateTime from,
                                                        LocalDateTime to,
                                                        int page, int size,
                                                        String sortBy, String sortDirection) {
        if (page < 0) page = 0;
        if (size <= 0) size = 20;
        else if (size > 100) size = 100;

        String sortField = normalizeSortProperty(sortBy);
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDirection) ? Sort.Direction.ASC : Sort.Direction.DESC;
        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortField));

        String currentUsername = getCurrentUsername();
        boolean isAdmin = currentUserIsAdmin();

        // Non-ADMIN users can only see their own notifications
        String effectiveRecipient = isAdmin ? recipientFilter : currentUsername;

        Specification<Notification> spec = buildSpec(effectiveRecipient, typeFilter, priorityFilter,
                statusFilter, relatedIncidentIdFilter, relatedResponseIdFilter, from, to);

        return notificationRepository.findAll(spec, pageable).map(NotificationResponse::fromEntity);
    }

    /**
     * Get a single notification by ID.
     * Non-ADMIN users can only access their own notifications.
     */
    @Transactional(readOnly = true)
    public NotificationResponse getNotificationById(Long id) {
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found with ID: " + id));

        enforceOwnership(notification);
        return NotificationResponse.fromEntity(notification);
    }

    /**
     * Mark a notification as READ.
     * Only the recipient or ADMIN can perform this operation.
     * Transition: SENT -> READ
     */
    public NotificationResponse markAsRead(Long id) {
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found with ID: " + id));

        enforceOwnership(notification);

        if (!notification.getStatus().canTransitionTo(NotificationStatus.READ)) {
            throw new InvalidStatusTransitionException(
                    String.format("Cannot transition notification from %s to READ", notification.getStatus())
            );
        }

        notification.setStatus(NotificationStatus.READ);
        notification.setReadAt(LocalDateTime.now());
        Notification updated = notificationRepository.save(notification);

        return NotificationResponse.fromEntity(updated);
    }

    // -------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------

    private void validateCreateRequest(CreateNotificationRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Request body cannot be null");
        }
        if (request.getRecipient() == null || request.getRecipient().trim().isEmpty()) {
            throw new IllegalArgumentException("recipient is required");
        }
        if (request.getType() == null) {
            throw new IllegalArgumentException("type is required");
        }
        if (request.getTitle() == null || request.getTitle().trim().isEmpty()) {
            throw new IllegalArgumentException("title is required");
        }
        if (request.getMessage() == null || request.getMessage().trim().isEmpty()) {
            throw new IllegalArgumentException("message is required");
        }
        if (request.getPriority() == null) {
            throw new IllegalArgumentException("priority is required");
        }
    }

    private String resolveRecipientRole(String role) {
        if (role != null && !role.trim().isEmpty()) {
            return role.trim();
        }
        return "UNKNOWN";
    }

    private void enforceOwnership(Notification notification) {
        if (currentUserIsAdmin()) {
            return; // ADMIN can access any notification
        }
        String currentUser = getCurrentUsername();
        if (!notification.getRecipient().equalsIgnoreCase(currentUser)) {
            throw new AccessForbiddenException(
                    "Access denied: you can only access your own notifications"
            );
        }
    }

    private boolean currentUserIsAdmin() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) return false;
        return auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(a -> "ROLE_ADMIN".equals(a));
    }

    private String getCurrentUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && auth.getName() != null
                && !"anonymousUser".equals(auth.getName())) {
            return auth.getName();
        }
        return "SYSTEM";
    }

    private Specification<Notification> buildSpec(String recipient,
                                                    NotificationType type,
                                                    NotificationPriority priority,
                                                    NotificationStatus status,
                                                    Long relatedIncidentId,
                                                    Long relatedResponseId,
                                                    LocalDateTime from,
                                                    LocalDateTime to) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (recipient != null && !recipient.trim().isEmpty()) {
                predicates.add(cb.equal(cb.lower(root.get("recipient")), recipient.trim().toLowerCase()));
            }
            if (type != null) {
                predicates.add(cb.equal(root.get("type"), type));
            }
            if (priority != null) {
                predicates.add(cb.equal(root.get("priority"), priority));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (relatedIncidentId != null) {
                predicates.add(cb.equal(root.get("relatedIncidentId"), relatedIncidentId));
            }
            if (relatedResponseId != null) {
                predicates.add(cb.equal(root.get("relatedResponseId"), relatedResponseId));
            }
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), from));
            }
            if (to != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), to));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private String normalizeSortProperty(String sortBy) {
        if (sortBy == null || sortBy.trim().isEmpty()) return "createdAt";
        return switch (sortBy.trim()) {
            case "id", "recipient", "recipientRole", "type", "priority", "status",
                 "createdAt", "sentAt", "readAt", "relatedIncidentId",
                 "relatedResourceId", "relatedResponseId" -> sortBy.trim();
            default -> "createdAt";
        };
    }
}
