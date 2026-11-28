package com.emergency.response.client;

import com.emergency.response.client.dto.CreateAuditRequest;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryRegistry;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.UUID;
import java.util.function.Supplier;

/**
 * Fire-and-forget audit helper for response-service.
 * <p>
 * Wraps every call with:
 * - auditServiceCircuitBreaker (trips at 60% failure over 10 calls, 15s open window)
 * - auditRetry (up to 2 attempts with 500ms backoff, transient errors only)
 * <p>
 * Audit failure MUST NOT break main business transaction.
 */
@Component
public class AuditClientHelper {

    private static final Logger log = LoggerFactory.getLogger(AuditClientHelper.class);

    private final AuditClient auditClient;
    private final CircuitBreaker circuitBreaker;
    private final Retry retry;

    public AuditClientHelper(AuditClient auditClient,
                              CircuitBreakerRegistry circuitBreakerRegistry,
                              RetryRegistry retryRegistry) {
        this.auditClient = auditClient;
        this.circuitBreaker = circuitBreakerRegistry.circuitBreaker("auditServiceCircuitBreaker");
        this.retry = retryRegistry.retry("auditRetry");

        this.circuitBreaker.getEventPublisher()
                .onStateTransition(e -> log.warn("[CircuitBreaker] auditServiceCircuitBreaker: {} -> {}",
                        e.getStateTransition().getFromState(), e.getStateTransition().getToState()))
                .onCallNotPermitted(e -> log.warn("[CircuitBreaker] auditServiceCircuitBreaker OPEN -- skipping audit"));

        this.retry.getEventPublisher()
                .onRetry(e -> log.warn("[Retry] auditRetry attempt #{}: {}", e.getNumberOfRetryAttempts(), e.getLastThrowable().getMessage()))
                .onError(e -> log.warn("[Retry] auditRetry exhausted after {} attempts", e.getNumberOfRetryAttempts()));
    }

    public void logAudit(String action, String serviceName, String entityType, String entityId, String details) {
        try {
            // Resolve context before entering lambda (request context may not be accessible inside)
            String token = null;
            String correlationId = null;
            String ipAddress = null;
            String username = null;
            String userRole = null;

            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attributes != null) {
                HttpServletRequest httpRequest = attributes.getRequest();
                token = httpRequest.getHeader("Authorization");
                correlationId = httpRequest.getHeader("X-Correlation-ID");
                ipAddress = httpRequest.getRemoteAddr();
            }
            if (correlationId == null || correlationId.trim().isEmpty()) {
                correlationId = UUID.randomUUID().toString();
            }

            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.isAuthenticated() && auth.getPrincipal() != null) {
                username = auth.getName();
                if (!auth.getAuthorities().isEmpty()) {
                    userRole = auth.getAuthorities().iterator().next().getAuthority();
                }
            }

            final String finalToken = token;
            final String finalCorrelationId = correlationId;
            final String finalIpAddress = ipAddress;
            final String finalUsername = username;
            final String finalUserRole = userRole;

            Supplier<Void> decorated = CircuitBreaker.decorateSupplier(circuitBreaker,
                    Retry.decorateSupplier(retry, () -> {
                        CreateAuditRequest request = new CreateAuditRequest(action, serviceName, entityType, entityId, details);
                        request.setCorrelationId(finalCorrelationId);
                        request.setIpAddress(finalIpAddress);
                        request.setUsername(finalUsername);
                        request.setUserRole(finalUserRole);
                        auditClient.createAudit(request, finalToken, finalCorrelationId);
                        return null;
                    }));

            decorated.get();

        } catch (io.github.resilience4j.circuitbreaker.CallNotPermittedException e) {
            log.warn("[Fallback] Audit skipped -- auditServiceCircuitBreaker OPEN for action={}, entity={}/{}", action, entityType, entityId);
        } catch (Exception e) {
            log.warn("[Fallback] Audit delivery failed after retries for action={} on entity {}/{}: {}",
                    action, entityType, entityId, e.getMessage());
        }
    }
}
