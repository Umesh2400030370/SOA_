package com.emergency.response.client;

import com.emergency.response.client.dto.CreateNotificationRequest;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.UUID;
import java.util.function.Supplier;

/**
 * Fire-and-forget notification helper for response-service.
 * <p>
 * Wraps every call with:
 * - notificationServiceCircuitBreaker (trips at 60% failure over 10 calls, 15s open window)
 * - notificationRetry (up to 2 attempts with 500ms backoff, transient errors only)
 * <p>
 * Notification delivery failure MUST NOT break core response/allocation workflow.
 * Circuit state is tracked so repeated failures reduce downstream pressure.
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

        // Log circuit state transitions
        this.circuitBreaker.getEventPublisher()
                .onStateTransition(e -> log.warn("[CircuitBreaker] notificationServiceCircuitBreaker: {} -> {}",
                        e.getStateTransition().getFromState(), e.getStateTransition().getToState()))
                .onCallNotPermitted(e -> log.warn("[CircuitBreaker] notificationServiceCircuitBreaker OPEN -- skipping notification"))
                .onError(e -> log.debug("[CircuitBreaker] notificationServiceCircuitBreaker recorded error: {}", e.getThrowable().getMessage()));

        this.retry.getEventPublisher()
                .onRetry(e -> log.warn("[Retry] notificationRetry attempt #{}: {}", e.getNumberOfRetryAttempts(), e.getLastThrowable().getMessage()))
                .onError(e -> log.warn("[Retry] notificationRetry exhausted after {} attempts: {}", e.getNumberOfRetryAttempts(), e.getLastThrowable().getMessage()));
    }

    /**
     * Send a notification -- protected by circuit breaker + retry.
     * Failures are swallowed; the main business operation is never affected.
     */
    public void sendNotification(String recipient, String recipientRole, String type,
                                  String title, String message, String priority,
                                  Long incidentId, Long resourceId, Long responseId) {
        try {
            Supplier<Void> decorated = CircuitBreaker.decorateSupplier(circuitBreaker,
                    Retry.decorateSupplier(retry, () -> {
                        CreateNotificationRequest req = new CreateNotificationRequest(
                                recipient, recipientRole, type, title, message, priority
                        );
                        req.setRelatedIncidentId(incidentId);
                        req.setRelatedResourceId(resourceId);
                        req.setRelatedResponseId(responseId);

                        String token = resolveToken();
                        String correlationId = resolveCorrelationId();
                        req.setCorrelationId(correlationId);

                        notificationClient.createNotification(req, token, correlationId);
                        return null;
                    }));

            decorated.get();
        } catch (io.github.resilience4j.circuitbreaker.CallNotPermittedException e) {
            log.warn("[Fallback] Notification skipped -- circuit OPEN for type={}, recipient={}", type, recipient);
        } catch (Exception e) {
            log.warn("[Fallback] Notification delivery failed after retries for type={}, recipient={}, incidentId={}: {}",
                    type, recipient, incidentId, e.getMessage());
        }
    }

    public void broadcastToAdmins(String type, String title, String message, String priority,
                                   Long incidentId) {
        broadcastToAdmins(type, title, message, priority, incidentId, null, null);
    }

    public void broadcastToAdmins(String type, String title, String message, String priority,
                                   Long incidentId, Long resourceId) {
        broadcastToAdmins(type, title, message, priority, incidentId, resourceId, null);
    }

    /**
     * Broadcast to all configured admin/official recipients.
     */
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
            String id = attributes.getRequest().getHeader("X-Correlation-ID");
            if (id != null && !id.trim().isEmpty()) return id;
        }
        return UUID.randomUUID().toString();
    }
}
