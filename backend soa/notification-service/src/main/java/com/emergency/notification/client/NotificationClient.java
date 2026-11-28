package com.emergency.notification.client;

import com.emergency.notification.dto.CreateNotificationRequest;
import com.emergency.notification.dto.NotificationResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

/**
 * Internal OpenFeign client for other microservices to create notifications.
 * <p>
 * Place this client in each consumer service's client package (incident-service,
 * response-service, resource-service) so they can call notification-service
 * via Eureka service discovery.
 */
@FeignClient(name = "NOTIFICATION-SERVICE")
public interface NotificationClient {

    @PostMapping("/api/notifications")
    NotificationResponse createNotification(
            @RequestBody CreateNotificationRequest request,
            @RequestHeader(value = "Authorization", required = false) String token,
            @RequestHeader(value = "X-Correlation-ID", required = false) String correlationId
    );
}
