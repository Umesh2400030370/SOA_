package com.emergency.response.client;

import com.emergency.response.client.dto.AvailabilityUpdateRequest;
import com.emergency.response.client.dto.IncidentDto;
import com.emergency.response.client.dto.ResourceDto;
import com.emergency.response.exception.ServiceUnavailableException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.function.Supplier;

/**
 * Resilient wrapper for business-critical Feign calls to Incident and Resource services.
 * <p>
 * Wraps calls with named circuit breakers:
 * - incidentServiceCircuitBreaker (CLOSED->OPEN at 50% failure rate over 10 calls)
 * - resourceServiceCircuitBreaker (same profile)
 * <p>
 * A failed call to either raises {@link ServiceUnavailableException} which maps to HTTP 503.
 * This ensures allocation NEVER falsely succeeds when a critical service is unavailable.
 */
@Component
public class ResilientServiceClient {

    private static final Logger log = LoggerFactory.getLogger(ResilientServiceClient.class);

    private final IncidentClient incidentClient;
    private final ResourceClient resourceClient;
    private final CircuitBreaker incidentCB;
    private final CircuitBreaker resourceCB;

    public ResilientServiceClient(IncidentClient incidentClient,
                                   ResourceClient resourceClient,
                                   CircuitBreakerRegistry circuitBreakerRegistry) {
        this.incidentClient = incidentClient;
        this.resourceClient = resourceClient;
        this.incidentCB = circuitBreakerRegistry.circuitBreaker("incidentServiceCircuitBreaker");
        this.resourceCB = circuitBreakerRegistry.circuitBreaker("resourceServiceCircuitBreaker");

        // Register event listeners for logging
        this.incidentCB.getEventPublisher()
                .onStateTransition(e -> log.warn("[CircuitBreaker] incidentServiceCircuitBreaker transitioned: {} -> {}",
                        e.getStateTransition().getFromState(), e.getStateTransition().getToState()))
                .onCallNotPermitted(e -> log.warn("[CircuitBreaker] incidentServiceCircuitBreaker OPEN -- call rejected"))
                .onError(e -> log.debug("[CircuitBreaker] incidentServiceCircuitBreaker recorded error: {}", e.getThrowable().getMessage()));

        this.resourceCB.getEventPublisher()
                .onStateTransition(e -> log.warn("[CircuitBreaker] resourceServiceCircuitBreaker transitioned: {} -> {}",
                        e.getStateTransition().getFromState(), e.getStateTransition().getToState()))
                .onCallNotPermitted(e -> log.warn("[CircuitBreaker] resourceServiceCircuitBreaker OPEN -- call rejected"))
                .onError(e -> log.debug("[CircuitBreaker] resourceServiceCircuitBreaker recorded error: {}", e.getThrowable().getMessage()));
    }

    /**
     * Fetch incident by ID via circuit-breaker protected Feign call.
     * Throws ServiceUnavailableException if incident service is down or CB is OPEN.
     */
    public IncidentDto getIncident(Long incidentId) {
        return executeWithCircuitBreaker(
                incidentCB,
                () -> incidentClient.getIncidentById(incidentId),
                "Incident Service is currently unavailable. Cannot verify incident " + incidentId + ". Please try again shortly."
        );
    }

    /**
     * Fetch available resources via circuit-breaker protected Feign call.
     */
    public List<ResourceDto> getAvailableResources(String type, String availability) {
        return executeWithCircuitBreaker(
                resourceCB,
                () -> resourceClient.getAvailableResources(type, availability),
                "Resource Service is currently unavailable. Cannot query available resources. Please try again shortly."
        );
    }

    /**
     * Update resource availability via circuit-breaker protected Feign call.
     */
    public void updateResourceAvailability(Long resourceId, String availability) {
        executeWithCircuitBreaker(
                resourceCB,
                () -> {
                    resourceClient.updateAvailability(resourceId, new AvailabilityUpdateRequest(availability));
                    return null;
                },
                "Resource Service is currently unavailable. Cannot update resource " + resourceId + ". Please try again shortly."
        );
    }

    private <T> T executeWithCircuitBreaker(CircuitBreaker cb, Supplier<T> supplier, String fallbackMessage) {
        Supplier<T> decorated = CircuitBreaker.decorateSupplier(cb, supplier);
        try {
            return decorated.get();
        } catch (io.github.resilience4j.circuitbreaker.CallNotPermittedException e) {
            log.warn("[CircuitBreaker] {} OPEN -- fallback executed", cb.getName());
            throw new ServiceUnavailableException(
                    "Circuit breaker is OPEN for " + cb.getName() + ". " + fallbackMessage);
        } catch (feign.FeignException.NotFound e) {
            throw e; // propagate 404 as-is
        } catch (feign.FeignException.Conflict e) {
            throw e; // propagate 409 as-is
        } catch (feign.FeignException.Unauthorized e) {
            throw e;
        } catch (feign.FeignException.Forbidden e) {
            throw e;
        } catch (feign.FeignException e) {
            log.error("[CircuitBreaker] {} downstream error (status={}): {}", cb.getName(), e.status(), e.getMessage());
            throw new ServiceUnavailableException(fallbackMessage, e);
        } catch (Exception e) {
            log.error("[CircuitBreaker] {} unexpected error: {}", cb.getName(), e.getMessage());
            throw new ServiceUnavailableException(fallbackMessage, e);
        }
    }
}
