package com.emergency.response.service;

import com.emergency.response.client.IncidentClient;
import com.emergency.response.client.ResourceClient;
import com.emergency.response.client.AuditClientHelper;
import com.emergency.response.client.dto.AvailabilityUpdateRequest;
import com.emergency.response.client.dto.IncidentDto;
import com.emergency.response.client.dto.ResourceDto;
import com.emergency.response.dto.CreateResponseRequest;
import com.emergency.response.dto.ResponseDTO;
import com.emergency.response.dto.ResponseHistoryResponse;
import com.emergency.response.dto.ResponseStatusUpdateRequest;
import com.emergency.response.exception.ConflictException;
import com.emergency.response.exception.InvalidResponseStatusTransitionException;
import com.emergency.response.exception.ResourceNotFoundException;
import com.emergency.response.exception.ResourceUnavailableException;
import com.emergency.response.model.Response;
import com.emergency.response.model.ResponseHistory;
import com.emergency.response.model.ResponseStatus;
import com.emergency.response.repository.ResponseHistoryRepository;
import com.emergency.response.repository.ResponseRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Service
public class ResponseService {

    private static final List<ResponseStatus> ACTIVE_STATUSES = List.of(
            ResponseStatus.ASSIGNED,
            ResponseStatus.DISPATCHED,
            ResponseStatus.IN_PROGRESS
    );

    private final ResponseRepository responseRepository;
    private final ResponseHistoryRepository responseHistoryRepository;
    private final IncidentClient incidentClient;
    private final ResourceClient resourceClient;
    private final AuditClientHelper auditClientHelper;
    private final com.emergency.response.client.NotificationClientHelper notificationClientHelper;
    private final ConcurrentHashMap<Long, Object> resourceLocks = new ConcurrentHashMap<>();

    public ResponseService(ResponseRepository responseRepository,
                           ResponseHistoryRepository responseHistoryRepository,
                           IncidentClient incidentClient,
                           ResourceClient resourceClient) {
        this(responseRepository, responseHistoryRepository, incidentClient, resourceClient, null, null);
    }

    @org.springframework.beans.factory.annotation.Autowired
    public ResponseService(ResponseRepository responseRepository,
                           ResponseHistoryRepository responseHistoryRepository,
                           IncidentClient incidentClient,
                           ResourceClient resourceClient,
                           @org.springframework.beans.factory.annotation.Autowired(required = false) AuditClientHelper auditClientHelper,
                           @org.springframework.beans.factory.annotation.Autowired(required = false) com.emergency.response.client.NotificationClientHelper notificationClientHelper) {
        this.responseRepository = responseRepository;
        this.responseHistoryRepository = responseHistoryRepository;
        this.incidentClient = incidentClient;
        this.resourceClient = resourceClient;
        this.auditClientHelper = auditClientHelper;
        this.notificationClientHelper = notificationClientHelper;
    }

    public ResponseDTO createResponse(CreateResponseRequest request) {
        return createResponse(request, "CREATED");
    }

    public ResponseDTO createResponse(CreateResponseRequest request, String historyReason) {
        if (request == null || request.getResourceId() == null || request.getIncidentId() == null) {
            throw new IllegalArgumentException("incidentId and resourceId are required");
        }

        Object lock = resourceLocks.computeIfAbsent(request.getResourceId(), k -> new Object());
        synchronized (lock) {
            return executeCreateResponse(request, historyReason != null ? historyReason : "CREATED");
        }
    }

    @Transactional
    protected ResponseDTO executeCreateResponse(CreateResponseRequest request, String historyReason) {
        // 1. Verify incident exists through Incident Service
        IncidentDto incident = incidentClient.getIncidentById(request.getIncidentId());
        if (incident == null) {
            throw new ResourceNotFoundException("Incident not found with ID: " + request.getIncidentId());
        }

        // 2. Verify incident is eligible for response (not CLOSED, not RESOLVED)
        String incidentStatus = incident.getStatus();
        if ("CLOSED".equalsIgnoreCase(incidentStatus) || "RESOLVED".equalsIgnoreCase(incidentStatus)) {
            throw new ConflictException("Incident with ID " + request.getIncidentId() + " is not eligible for response (Current status: " + incidentStatus + ")");
        }

        // 3. Verify resource exists through Resource Service
        ResourceDto resource = resourceClient.getResourceById(request.getResourceId());
        if (resource == null) {
            throw new ResourceNotFoundException("Resource not found with ID: " + request.getResourceId());
        }

        // 4. Verify resource availability is AVAILABLE
        if (!"AVAILABLE".equalsIgnoreCase(resource.getAvailability())) {
            throw new ResourceUnavailableException("Resource with ID " + request.getResourceId() + " is not AVAILABLE (Current status: " + resource.getAvailability() + ")");
        }

        // 5. Prevent duplicate active assignment of the same resource
        if (responseRepository.existsByResourceIdAndResponseStatusIn(request.getResourceId(), ACTIVE_STATUSES)) {
            throw new ConflictException("Resource with ID " + request.getResourceId() + " is already assigned to an active response");
        }

        // Also prevent duplicate active responses for the same incident/resource combination
        if (responseRepository.existsByIncidentIdAndResourceIdAndResponseStatusIn(request.getIncidentId(), request.getResourceId(), ACTIVE_STATUSES)) {
            throw new ConflictException("Resource with ID " + request.getResourceId() + " is already assigned to an active response for incident " + request.getIncidentId());
        }

        // 6 & 7 & 8. Create response with status = ASSIGNED, assignedAt, assignedBy
        String username = getCurrentUsername();
        Response response = new Response(
                request.getIncidentId(),
                request.getResourceId(),
                ResponseStatus.ASSIGNED
        );
        response.setAssignedAt(LocalDateTime.now());
        response.setAssignedBy(username);
        Response saved = responseRepository.save(response);

        // 9. Change resource availability to DISPATCHED
        resourceClient.updateAvailability(request.getResourceId(), new AvailabilityUpdateRequest("DISPATCHED"));

        // 10. Create response history
        ResponseHistory history = new ResponseHistory(
                saved.getResponseId(),
                null,
                ResponseStatus.ASSIGNED,
                username,
                historyReason
        );
        responseHistoryRepository.save(history);

        if (auditClientHelper != null) {
            auditClientHelper.logAudit(
                    "RESPONSE_CREATED",
                    "response-service",
                    "RESPONSE",
                    String.valueOf(saved.getResponseId()),
                    String.format("incidentId=%d, resourceId=%d, responseId=%d, status=%s",
                            saved.getIncidentId(), saved.getResourceId(), saved.getResponseId(), saved.getResponseStatus())
            );
        }

        if (notificationClientHelper != null) {
            notificationClientHelper.broadcastToAdmins(
                    "RESOURCE_ALLOCATED",
                    String.format("Resource Allocated for Incident #%d", saved.getIncidentId()),
                    String.format("Resource #%d has been allocated to Incident #%d (Response #%d)",
                            saved.getResourceId(), saved.getIncidentId(), saved.getResponseId()),
                    "HIGH",
                    saved.getIncidentId(), saved.getResourceId(), saved.getResponseId()
            );
        }

        return ResponseDTO.fromEntity(saved);
    }

    public List<ResponseDTO> getAllResponses() {
        return responseRepository.findAll().stream()
                .map(ResponseDTO::fromEntity)
                .collect(Collectors.toList());
    }

    public ResponseDTO getResponseById(Long id) {
        Response response = responseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Response not found with ID: " + id));
        return ResponseDTO.fromEntity(response);
    }

    @Transactional
    public ResponseDTO updateResponseStatus(Long id, ResponseStatusUpdateRequest request) {
        Response response = responseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Response not found with ID: " + id));

        ResponseStatus targetStatus = request != null ? request.getStatus() : null;
        if (targetStatus == null) {
            throw new IllegalArgumentException("Target status is required");
        }

        ResponseStatus currentStatus = response.getResponseStatus();
        if (!currentStatus.canTransitionTo(targetStatus)) {
            throw new InvalidResponseStatusTransitionException(
                    String.format("Invalid response status transition from %s to %s", currentStatus, targetStatus)
            );
        }

        // Update timestamps without unnecessarily overwriting
        LocalDateTime now = LocalDateTime.now();
        switch (targetStatus) {
            case DISPATCHED -> {
                if (response.getDispatchedAt() == null) {
                    response.setDispatchedAt(now);
                }
            }
            case IN_PROGRESS -> {
                if (response.getStartedAt() == null) {
                    response.setStartedAt(now);
                }
            }
            case COMPLETED -> {
                if (response.getCompletedAt() == null) {
                    response.setCompletedAt(now);
                }
            }
            case CANCELLED -> {
                if (response.getCancelledAt() == null) {
                    response.setCancelledAt(now);
                }
            }
            default -> {}
        }

        response.setResponseStatus(targetStatus);
        Response updated = responseRepository.save(response);

        // Synchronize resource availability
        if (targetStatus == ResponseStatus.COMPLETED || targetStatus == ResponseStatus.CANCELLED) {
            boolean hasOtherActive = responseRepository.existsByResourceIdAndResponseStatusInAndResponseIdNot(
                    response.getResourceId(), ACTIVE_STATUSES, response.getResponseId()
            );
            if (!hasOtherActive) {
                resourceClient.updateAvailability(response.getResourceId(), new AvailabilityUpdateRequest("AVAILABLE"));
            }
        } else if (targetStatus == ResponseStatus.DISPATCHED || targetStatus == ResponseStatus.IN_PROGRESS) {
            ResourceDto currentResource = resourceClient.getResourceById(response.getResourceId());
            if (currentResource != null && !"DISPATCHED".equalsIgnoreCase(currentResource.getAvailability())) {
                resourceClient.updateAvailability(response.getResourceId(), new AvailabilityUpdateRequest("DISPATCHED"));
            }
        }

        // Create response history
        String username = getCurrentUsername();
        String reason = (request.getReason() != null && !request.getReason().trim().isEmpty())
                ? request.getReason().trim()
                : ("Status transition from " + currentStatus + " to " + targetStatus);

        ResponseHistory history = new ResponseHistory(
                updated.getResponseId(),
                currentStatus,
                targetStatus,
                username,
                reason
        );
        responseHistoryRepository.save(history);

        if (auditClientHelper != null) {
            auditClientHelper.logAudit(
                    "RESPONSE_STATUS_CHANGED",
                    "response-service",
                    "RESPONSE",
                    String.valueOf(updated.getResponseId()),
                    String.format("incidentId=%d, resourceId=%d, responseId=%d, from=%s, to=%s",
                            updated.getIncidentId(), updated.getResourceId(), updated.getResponseId(), currentStatus, targetStatus)
            );

            if (targetStatus == ResponseStatus.COMPLETED) {
                auditClientHelper.logAudit(
                        "RESPONSE_COMPLETED",
                        "response-service",
                        "RESPONSE",
                        String.valueOf(updated.getResponseId()),
                        String.format("incidentId=%d, resourceId=%d, responseId=%d, status=COMPLETED",
                                updated.getIncidentId(), updated.getResourceId(), updated.getResponseId())
                );
            } else if (targetStatus == ResponseStatus.CANCELLED) {
                auditClientHelper.logAudit(
                        "RESPONSE_CANCELLED",
                        "response-service",
                        "RESPONSE",
                        String.valueOf(updated.getResponseId()),
                        String.format("incidentId=%d, resourceId=%d, responseId=%d, status=CANCELLED",
                                updated.getIncidentId(), updated.getResourceId(), updated.getResponseId())
                );
            }
        }

        if (notificationClientHelper != null) {
            if (targetStatus == ResponseStatus.DISPATCHED) {
                notificationClientHelper.broadcastToAdmins(
                        "RESPONSE_DISPATCHED",
                        String.format("Response #%d Dispatched", updated.getResponseId()),
                        String.format("Resource #%d has been dispatched for Incident #%d",
                                updated.getResourceId(), updated.getIncidentId()),
                        "HIGH",
                        updated.getIncidentId(), updated.getResourceId(), updated.getResponseId()
                );
            } else if (targetStatus == ResponseStatus.COMPLETED) {
                notificationClientHelper.broadcastToAdmins(
                        "RESPONSE_COMPLETED",
                        String.format("Response #%d Completed", updated.getResponseId()),
                        String.format("Response for Incident #%d has been completed by Resource #%d",
                                updated.getIncidentId(), updated.getResourceId()),
                        "MEDIUM",
                        updated.getIncidentId(), updated.getResourceId(), updated.getResponseId()
                );
            } else if (targetStatus == ResponseStatus.CANCELLED) {
                notificationClientHelper.broadcastToAdmins(
                        "RESPONSE_CANCELLED",
                        String.format("Response #%d Cancelled", updated.getResponseId()),
                        String.format("Response #%d for Incident #%d has been cancelled",
                                updated.getResponseId(), updated.getIncidentId()),
                        "MEDIUM",
                        updated.getIncidentId(), updated.getResourceId(), updated.getResponseId()
                );
            }
        }

        return ResponseDTO.fromEntity(updated);
    }

    @Transactional(readOnly = true)
    public List<ResponseHistoryResponse> getResponseHistory(Long responseId) {
        if (!responseRepository.existsById(responseId)) {
            throw new ResourceNotFoundException("Response not found with ID: " + responseId);
        }
        return responseHistoryRepository.findByResponseIdOrderByChangedAtDesc(responseId).stream()
                .map(ResponseHistoryResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Page<ResponseDTO> searchResponses(Long incidentId, Long resourceId, ResponseStatus status,
                                             int page, int size, String sortBy, String sortDirection) {
        if (page < 0) {
            page = 0;
        }
        if (size <= 0) {
            size = 20;
        } else if (size > 100) {
            size = 100;
        }

        String sortField = normalizeSortProperty(sortBy);
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDirection) ? Sort.Direction.ASC : Sort.Direction.DESC;
        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortField));

        Specification<Response> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (incidentId != null) {
                predicates.add(cb.equal(root.get("incidentId"), incidentId));
            }
            if (resourceId != null) {
                predicates.add(cb.equal(root.get("resourceId"), resourceId));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("responseStatus"), status));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        return responseRepository.findAll(spec, pageable).map(ResponseDTO::fromEntity);
    }

    @Transactional(readOnly = true)
    public List<ResponseDTO> getResponsesByIncidentId(Long incidentId) {
        return responseRepository.findByIncidentIdOrderByCreatedAtDesc(incidentId).stream()
                .map(ResponseDTO::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<ResponseDTO> getResponsesByResourceId(Long resourceId) {
        return responseRepository.findByResourceIdOrderByCreatedAtDesc(resourceId).stream()
                .map(ResponseDTO::fromEntity)
                .collect(Collectors.toList());
    }

    private String normalizeSortProperty(String sortBy) {
        if (sortBy == null || sortBy.trim().isEmpty()) {
            return "createdAt";
        }
        String clean = sortBy.trim();
        if ("status".equalsIgnoreCase(clean)) {
            return "responseStatus";
        }
        return switch (clean) {
            case "responseId", "incidentId", "resourceId", "responseStatus",
                 "createdAt", "updatedAt", "assignedAt", "dispatchedAt",
                 "startedAt", "completedAt", "cancelledAt", "assignedBy" -> clean;
            default -> "createdAt";
        };
    }

    private String getCurrentUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getName() != null && !auth.getName().trim().isEmpty() && !"anonymousUser".equals(auth.getName())) {
            return auth.getName();
        }
        return "SYSTEM";
    }
}
