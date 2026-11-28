package com.emergency.response.service;

import com.emergency.response.allocation.IncidentResourceMapper;
import com.emergency.response.allocation.ResourceSelectionStrategy;
import com.emergency.response.client.AuditClientHelper;
import com.emergency.response.client.NotificationClientHelper;
import com.emergency.response.client.ResilientServiceClient;
import com.emergency.response.client.dto.IncidentDto;
import com.emergency.response.client.dto.ResourceDto;
import com.emergency.response.dto.AllocationRequest;
import com.emergency.response.dto.AllocationResponseDTO;
import com.emergency.response.dto.CreateResponseRequest;
import com.emergency.response.dto.ResponseDTO;
import com.emergency.response.exception.ConflictException;
import com.emergency.response.exception.ResourceNotFoundException;
import com.emergency.response.model.ResponseStatus;
import com.emergency.response.repository.ResponseRepository;
import io.github.resilience4j.bulkhead.annotation.Bulkhead;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Orchestrates automatic emergency resource allocation across Incident, Resource, and Response services.
 * <p>
 * Architecture note: Because this workflow spans distributed microservices via REST/OpenFeign,
 * a single database @Transactional annotation cannot provide distributed 2PC atomicity.
 * Compensating transactions (reverting dispatched resources back to AVAILABLE) are executed upon failure.
 */
@Service
public class AllocationService {

    private static final Logger log = LoggerFactory.getLogger(AllocationService.class);

    private static final List<ResponseStatus> ACTIVE_STATUSES = List.of(
            ResponseStatus.ASSIGNED,
            ResponseStatus.DISPATCHED,
            ResponseStatus.IN_PROGRESS
    );

    private final ResilientServiceClient resilientServiceClient;
    private final ResponseService responseService;
    private final ResponseRepository responseRepository;
    private final IncidentResourceMapper incidentResourceMapper;
    private final ResourceSelectionStrategy resourceSelectionStrategy;
    private final AuditClientHelper auditClientHelper;
    private final NotificationClientHelper notificationClientHelper;

    // Mutex per incidentId to prevent simultaneous allocations for the same incident
    private final ConcurrentHashMap<Long, Object> incidentLocks = new ConcurrentHashMap<>();

    public AllocationService(ResilientServiceClient resilientServiceClient,
                             ResponseService responseService,
                             ResponseRepository responseRepository,
                             IncidentResourceMapper incidentResourceMapper,
                             ResourceSelectionStrategy resourceSelectionStrategy) {
        this(resilientServiceClient, responseService, responseRepository, incidentResourceMapper, resourceSelectionStrategy, null, null);
    }

    @org.springframework.beans.factory.annotation.Autowired
    public AllocationService(ResilientServiceClient resilientServiceClient,
                             ResponseService responseService,
                             ResponseRepository responseRepository,
                             IncidentResourceMapper incidentResourceMapper,
                             ResourceSelectionStrategy resourceSelectionStrategy,
                             @org.springframework.beans.factory.annotation.Autowired(required = false) AuditClientHelper auditClientHelper,
                             @org.springframework.beans.factory.annotation.Autowired(required = false) NotificationClientHelper notificationClientHelper) {
        this.resilientServiceClient = resilientServiceClient;
        this.responseService = responseService;
        this.responseRepository = responseRepository;
        this.incidentResourceMapper = incidentResourceMapper;
        this.resourceSelectionStrategy = resourceSelectionStrategy;
        this.auditClientHelper = auditClientHelper;
        this.notificationClientHelper = notificationClientHelper;
    }

    @Bulkhead(name = "allocationBulkhead")
    public AllocationResponseDTO allocateResourceForIncident(Long incidentId, AllocationRequest request) {
        if (incidentId == null) {
            throw new IllegalArgumentException("Incident ID is required");
        }

        Object lock = incidentLocks.computeIfAbsent(incidentId, k -> new Object());
        synchronized (lock) {
            return executeAllocation(incidentId, request);
        }
    }

    private AllocationResponseDTO executeAllocation(Long incidentId, AllocationRequest request) {
        // 1. Verify incident exists -- protected by incidentServiceCircuitBreaker
        IncidentDto incident = resilientServiceClient.getIncident(incidentId);
        if (incident == null) {
            throw new ResourceNotFoundException("Incident not found with ID: " + incidentId);
        }

        // 2. Verify incident eligibility (only REPORTED, VERIFIED, ACTIVE are eligible; not CLOSED or RESOLVED)
        String incidentStatus = incident.getStatus();
        if ("CLOSED".equalsIgnoreCase(incidentStatus) || "RESOLVED".equalsIgnoreCase(incidentStatus)) {
            throw new ConflictException("Incident with ID " + incidentId + " is not eligible for resource allocation (Current status: " + incidentStatus + ")");
        }

        // 3. Verify no duplicate active response exists for this incident
        if (responseRepository.existsByIncidentIdAndResponseStatusIn(incidentId, ACTIVE_STATUSES)) {
            throw new ConflictException("Incident with ID " + incidentId + " already has an active response assignment");
        }

        // 4. Determine required resource type (honoring preferredResourceType if provided)
        String requiredType;
        if (request != null && request.getPreferredResourceType() != null && !request.getPreferredResourceType().trim().isEmpty()) {
            requiredType = request.getPreferredResourceType().trim().toUpperCase(Locale.ROOT);
        } else {
            requiredType = incidentResourceMapper.determineResourceType(incident);
        }

        // Target location for matching preference
        String targetLocation = (request != null && request.getLocation() != null && !request.getLocation().trim().isEmpty())
                ? request.getLocation().trim()
                : incident.getLocation();

        // 5. Query Resource Service for AVAILABLE resources -- protected by resourceServiceCircuitBreaker
        List<ResourceDto> availableResources = resilientServiceClient.getAvailableResources(requiredType, null);

        // 6, 7 & 8. Select one suitable resource using deterministic selection strategy
        Optional<ResourceDto> selectedOpt = resourceSelectionStrategy.selectResource(
                availableResources, requiredType, targetLocation
        );

        // 5. If no suitable resource exists: return 409 Conflict without creating response or changing status
        if (selectedOpt.isEmpty()) {
            throw new ConflictException("No suitable resource is currently available for this incident.");
        }

        ResourceDto selectedResource = selectedOpt.get();
        Long resourceId = selectedResource.getResourceId();

        // 9 & 10. Create response assignment and dispatch resource
        ResponseDTO responseDTO;
        try {
            responseDTO = responseService.createResponse(
                    new CreateResponseRequest(incidentId, resourceId),
                    "AUTOMATIC_RESOURCE_ALLOCATION"
            );
        } catch (Exception e) {
            log.error("Failed to create response assignment for incident {} and resource {}. Executing compensation.",
                    incidentId, resourceId, e);
            // Compensating action: revert resource availability back to AVAILABLE if it was touched
            compensateResource(resourceId);
            throw e;
        }

        if (auditClientHelper != null) {
            try {
                auditClientHelper.logAudit(
                        "AUTOMATIC_RESOURCE_ALLOCATION",
                        "response-service",
                        "RESPONSE",
                        String.valueOf(responseDTO.getResponseId()),
                        String.format("incidentId=%d, resourceId=%d, responseId=%d, status=%s, resourceType=%s",
                                incidentId, resourceId, responseDTO.getResponseId(), responseDTO.getResponseStatus(), selectedResource.getType())
                );
            } catch (Exception e) {
                log.warn("[Allocation] Audit logging failed (non-fatal): {}", e.getMessage());
            }
        }

        if (notificationClientHelper != null) {
            try {
                notificationClientHelper.broadcastToAdmins(
                        "RESOURCE_ALLOCATED",
                        String.format("Automatic Allocation: Incident #%d", incidentId),
                        String.format("Resource #%d (%s) automatically allocated to Incident #%d (Response #%d)",
                                resourceId, selectedResource.getType(), incidentId, responseDTO.getResponseId()),
                        "HIGH",
                        incidentId, resourceId, responseDTO.getResponseId()
                );
            } catch (Exception e) {
                log.warn("[Allocation] Notification broadcast failed (non-fatal): {}", e.getMessage());
            }
        }

        // 11. Return response plus allocation details
        return new AllocationResponseDTO(
                incidentId,
                resourceId,
                selectedResource.getType(),
                selectedResource.getLocation(),
                responseDTO.getResponseId(),
                responseDTO.getResponseStatus(),
                "Resource allocated successfully"
        );
    }

    private void compensateResource(Long resourceId) {
        try {
            boolean hasOtherActive = responseRepository.existsByResourceIdAndResponseStatusIn(resourceId, ACTIVE_STATUSES);
            if (!hasOtherActive) {
                resilientServiceClient.updateResourceAvailability(resourceId, "AVAILABLE");
                log.info("Compensated resource {} back to AVAILABLE", resourceId);
            }
        } catch (Exception ex) {
            log.warn("Compensating action failed for resource {}: {}", resourceId, ex.getMessage());
        }
    }
}
