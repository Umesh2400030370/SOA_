package com.emergency.incident.client;

import com.emergency.incident.client.dto.CreateNotificationRequest;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryRegistry;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.UUID;
import java.util.function.Supplier;

/**
 * Fire-and-forget notification helper for incident-service.
 * <p>
 * Wraps every call with:
 * - notificationServiceCircuitBreaker (trips at 60% failure over 10 calls, 15s open window)
 * - notificationRetry (up to 2 attempts, transient errors only)
 * <p>
 * Notification failure MUST NOT break core incident business operations.
 */
@Component
public class NotificationClientHelper {

    private static final Logger log = LoggerFactory.getLogger(NotificationClientHelper.class);

    private final NotificationClient notificationClient;
    private final CircuitBreaker circuitBreaker;
    private final Retry retry;

    @Value("${notification.default.admin-recipients:admin}")
    private String adminRecipients = "admin";

    @Value("${notification.default.official-recipients:emergency_official}")
    private String officialRecipients = "emergency_official";

    public NotificationClientHelper(NotificationClient notificationClient,
                                     CircuitBreakerRegistry circuitBreakerRegistry,
                                     RetryRegistry retryRegistry) {
        this.notificationClient = notificationClient;
        this.circuitBreaker = circuitBreakerRegistry.circuitBreaker("notificationServiceCircuitBreaker");
        this.retry = retryRegistry.retry("notificationRetry");

        this.circuitBreaker.getEventPublisher()
                .onStateTransition(e -> log.warn("[CircuitBreaker] notificationServiceCircuitBreaker: {} -> {}",
                        e.getStateTransition().getFromState(), e.getStateTransition().getToState()))
                .onCallNotPermitted(e -> log.warn("[CircuitBreaker] notificationServiceCircuitBreaker OPEN -- skipping notification"));

        this.retry.getEventPublisher()
                .onRetry(e -> log.warn("[Retry] notificationRetry attempt #{}: {}", e.getNumberOfRetryAttempts(), e.getLastThrowable().getMessage()))
                .onError(e -> log.warn("[Retry] notificationRetry exhausted after {} attempts", e.getNumberOfRetryAttempts()));
    }

    public void sendNotification(String recipient, String recipientRole, String type,
                                  String title, String message, String priority,
                                  Long incidentId, Long resourceId, Long responseId) {
        try {
            String token = resolveToken();
            String correlationId = resolveCorrelationId();

            Supplier<Void> decorated = CircuitBreaker.decorateSupplier(circuitBreaker,
                    Retry.decorateSupplier(retry, () -> {
                        CreateNotificationRequest req = new CreateNotificationRequest(
                                recipient, recipientRole, type, title, message, priority
                        );
                        req.setRelatedIncidentId(incidentId);
                        req.setRelatedResourceId(resourceId);
                        req.setRelatedResponseId(responseId);
                        req.setCorrelationId(correlationId);
                        notificationClient.createNotification(req, token, correlationId);
                        return null;
                    }));

            decorated.get();

        } catch (io.github.resilience4j.circuitbreaker.CallNotPermittedException e) {
            log.warn("[Fallback] Notification skipped -- circuit OPEN for type={}, recipient={}", type, recipient);
        } catch (Exception e) {
            log.warn("[Fallback] Notification failed after retries for type={}, recipient={}, incidentId={}: {}",
                    type, recipient, incidentId, e.getMessage());
        }
    }

    public void sendNotification(String recipient, String recipientRole, String type,
                                  String title, String message, String priority,
                                  Long incidentId) {
        sendNotification(recipient, recipientRole, type, title, message, priority, incidentId, null, null);
    }

    public void broadcastToAdmins(String type, String title, String message, String priority,
                                   Long incidentId) {
        broadcastToAdmins(type, title, message, priority, incidentId, null, null);
    }

    public void broadcastToAdmins(String type, String title, String message, String priority,
                                   Long incidentId, Long resourceId, Long responseId) {
        for (String recipient : adminRecipients.split(",")) {
            sendNotification(recipient.trim(), "ADMIN", type, title, message, priority,
                    incidentId, resourceId, responseId);
        }
        for (String recipient : officialRecipients.split(",")) {
            sendNotification(recipient.trim(), "EMERGENCY_OFFICIAL", type, title, message, priority,
                    incidentId, resourceId, responseId);
        }
    }

    private String resolveToken() {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes != null) {
            return attributes.getRequest().getHeader("Authorization");
        }
        return null;
    }

    private String resolveCorrelationId() {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes != null) {
            HttpServletRequest request = attributes.getRequest();
            String id = request.getHeader("X-Correlation-ID");
            if (id != null && !id.trim().isEmpty()) return id;
        }
        return UUID.randomUUID().toString();
    }
}
