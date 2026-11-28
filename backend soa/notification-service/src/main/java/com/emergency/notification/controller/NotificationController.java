package com.emergency.notification.controller;

import com.emergency.notification.dto.CreateNotificationRequest;
import com.emergency.notification.dto.NotificationResponse;
import com.emergency.notification.model.NotificationPriority;
import com.emergency.notification.model.NotificationStatus;
import com.emergency.notification.model.NotificationType;
import com.emergency.notification.service.NotificationService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    /**
     * POST /api/notifications
     * Create a notification. Returns 201 Created.
     */
    @PostMapping
    public ResponseEntity<NotificationResponse> createNotification(
            @RequestBody CreateNotificationRequest request,
            @RequestHeader(value = "X-Correlation-ID", required = false) String correlationId) {
        NotificationResponse response = notificationService.createNotification(request, correlationId);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /**
     * GET /api/notifications
     * Paginated, filtered list. Non-ADMIN users only see own notifications.
     */
    @GetMapping
    public ResponseEntity<Page<NotificationResponse>> getNotifications(
            @RequestParam(required = false) String recipient,
            @RequestParam(required = false) NotificationType type,
            @RequestParam(required = false) NotificationPriority priority,
            @RequestParam(required = false) NotificationStatus status,
            @RequestParam(required = false) Long relatedIncidentId,
            @RequestParam(required = false) Long relatedResponseId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDirection) {
        Page<NotificationResponse> results = notificationService.getNotifications(
                recipient, type, priority, status,
                relatedIncidentId, relatedResponseId,
                from, to, page, size, sortBy, sortDirection
        );
        return ResponseEntity.ok(results);
    }

    /**
     * GET /api/notifications/{id}
     * Get notification by ID. Non-ADMIN users can only access their own.
     */
    @GetMapping("/{id}")
    public ResponseEntity<NotificationResponse> getNotificationById(@PathVariable Long id) {
        NotificationResponse response = notificationService.getNotificationById(id);
        return ResponseEntity.ok(response);
    }

    /**
     * PUT /api/notifications/{id}/read
     * Mark a notification as READ. Only the recipient or ADMIN.
     */
    @PutMapping("/{id}/read")
    public ResponseEntity<NotificationResponse> markAsRead(@PathVariable Long id) {
        NotificationResponse response = notificationService.markAsRead(id);
        return ResponseEntity.ok(response);
    }
}
