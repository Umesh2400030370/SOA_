package com.emergency.incident.service;

import com.emergency.incident.dto.IncidentHistoryResponse;
import com.emergency.incident.dto.IncidentRequest;
import com.emergency.incident.dto.IncidentResponse;
import com.emergency.incident.dto.StatusUpdateRequest;
import com.emergency.incident.exception.ConflictException;
import com.emergency.incident.exception.InvalidStatusTransitionException;
import com.emergency.incident.exception.ResourceNotFoundException;
import com.emergency.incident.model.Incident;
import com.emergency.incident.model.IncidentHistory;
import com.emergency.incident.model.IncidentStatus;
import com.emergency.incident.model.Priority;
import com.emergency.incident.model.Severity;
import com.emergency.incident.repository.IncidentHistoryRepository;
import com.emergency.incident.repository.IncidentRepository;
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
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional
public class IncidentService {

    private final IncidentRepository incidentRepository;
    private final IncidentHistoryRepository incidentHistoryRepository;
    private final com.emergency.incident.client.AuditClientHelper auditClientHelper;
    private final com.emergency.incident.client.NotificationClientHelper notificationClientHelper;

    public IncidentService(IncidentRepository incidentRepository, IncidentHistoryRepository incidentHistoryRepository) {
        this(incidentRepository, incidentHistoryRepository, null, null);
    }

    @org.springframework.beans.factory.annotation.Autowired
    public IncidentService(IncidentRepository incidentRepository,
                           IncidentHistoryRepository incidentHistoryRepository,
                           @org.springframework.beans.factory.annotation.Autowired(required = false) com.emergency.incident.client.AuditClientHelper auditClientHelper,
                           @org.springframework.beans.factory.annotation.Autowired(required = false) com.emergency.incident.client.NotificationClientHelper notificationClientHelper) {
        this.incidentRepository = incidentRepository;
        this.incidentHistoryRepository = incidentHistoryRepository;
        this.auditClientHelper = auditClientHelper;
        this.notificationClientHelper = notificationClientHelper;
    }

    public IncidentResponse createIncident(IncidentRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Request body cannot be null");
        }
        if (request.getLocation() == null || request.getLocation().trim().isEmpty()) {
            throw new IllegalArgumentException("Location is required");
        }
        if (request.getDescription() == null || request.getDescription().trim().isEmpty()) {
            throw new IllegalArgumentException("Description is required");
        }
        if (request.getSeverity() == null) {
            throw new IllegalArgumentException("Severity is required");
        }
        if (request.getPriority() == null) {
            request.setPriority(Priority.MEDIUM);
        }
        if (request.getStatus() != null && (request.getStatus() == IncidentStatus.CLOSED || request.getStatus() == IncidentStatus.RESOLVED)) {
            throw new IllegalArgumentException("New incidents cannot be created directly as CLOSED or RESOLVED");
        }

        Incident incident = new Incident();
        incident.setLocation(request.getLocation().trim());
        incident.setDescription(request.getDescription().trim());
        incident.setSeverity(request.getSeverity());
        incident.setPriority(request.getPriority());
        incident.setStatus(IncidentStatus.REPORTED);
        incident.setCreatedAt(LocalDateTime.now());
        incident.setUpdatedAt(LocalDateTime.now());

        Incident saved = incidentRepository.save(incident);

        String changedBy = getCurrentUsername();
        incidentHistoryRepository.save(new IncidentHistory(saved.getIncidentId(), null, IncidentStatus.REPORTED, changedBy));

        if (auditClientHelper != null) {
            auditClientHelper.logAudit(
                    "INCIDENT_CREATED",
                    "incident-service",
                    "INCIDENT",
                    String.valueOf(saved.getIncidentId()),
                    String.format("location=%s, severity=%s, priority=%s, status=%s",
                            saved.getLocation(), saved.getSeverity(), saved.getPriority(), saved.getStatus())
            );
        }

        if (notificationClientHelper != null) {
            notificationClientHelper.broadcastToAdmins(
                    "INCIDENT_CREATED",
                    "New Incident Reported",
                    String.format("Incident #%d reported at %s (Severity: %s, Priority: %s)",
                            saved.getIncidentId(), saved.getLocation(), saved.getSeverity(), saved.getPriority()),
                    "HIGH",
                    saved.getIncidentId()
            );
        }

        return IncidentResponse.fromEntity(saved);
    }

    @Transactional(readOnly = true)
    public List<IncidentResponse> getAllIncidents() {
        return incidentRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt")).stream()
                .map(IncidentResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public IncidentResponse getIncidentById(Long id) {
        Incident incident = incidentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Incident not found with ID: " + id));
        return IncidentResponse.fromEntity(incident);
    }

    public IncidentResponse updateIncident(Long id, IncidentRequest request) {
        Incident incident = incidentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Incident not found with ID: " + id));

        if (request.getLocation() != null && !request.getLocation().trim().isEmpty()) {
            incident.setLocation(request.getLocation().trim());
        }
        if (request.getDescription() != null && !request.getDescription().trim().isEmpty()) {
            incident.setDescription(request.getDescription().trim());
        }
        if (request.getSeverity() != null) {
            incident.setSeverity(request.getSeverity());
        }
        if (request.getPriority() != null) {
            incident.setPriority(request.getPriority());
        }

        incident.setUpdatedAt(LocalDateTime.now());
        Incident updated = incidentRepository.save(incident);

        if (auditClientHelper != null) {
            auditClientHelper.logAudit(
                    "INCIDENT_METADATA_UPDATED",
                    "incident-service",
                    "INCIDENT",
                    String.valueOf(updated.getIncidentId()),
                    String.format("location=%s, severity=%s, priority=%s, description=%s",
                            updated.getLocation(), updated.getSeverity(), updated.getPriority(), updated.getDescription())
            );
        }

        return IncidentResponse.fromEntity(updated);
    }

    public IncidentResponse updateIncidentStatus(Long id, StatusUpdateRequest request) {
        if (request == null || request.getStatus() == null) {
            throw new IllegalArgumentException("Status is required");
        }

        Incident incident = incidentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Incident not found with ID: " + id));

        IncidentStatus oldStatus = incident.getStatus();
        IncidentStatus newStatus = request.getStatus();

        if (oldStatus == IncidentStatus.CLOSED) {
            throw new InvalidStatusTransitionException("Incident is CLOSED and cannot transition to another status");
        }

        if (!oldStatus.canTransitionTo(newStatus)) {
            throw new InvalidStatusTransitionException(
                    String.format("Invalid status transition from %s to %s", oldStatus, newStatus)
            );
        }

        if (newStatus == IncidentStatus.RESOLVED) {
            incident.setResolvedAt(LocalDateTime.now());
        } else if (newStatus == IncidentStatus.CLOSED) {
            incident.setClosedAt(LocalDateTime.now());
        }

        incident.setStatus(newStatus);
        incident.setUpdatedAt(LocalDateTime.now());
        Incident updated = incidentRepository.save(incident);

        String changedBy = getCurrentUsername();
        incidentHistoryRepository.save(new IncidentHistory(updated.getIncidentId(), oldStatus, newStatus, changedBy));

        if (auditClientHelper != null) {
            auditClientHelper.logAudit(
                    "INCIDENT_STATUS_TRANSITION",
                    "incident-service",
                    "INCIDENT",
                    String.valueOf(updated.getIncidentId()),
                    String.format("from=%s, to=%s", oldStatus, newStatus)
            );

            if (newStatus == IncidentStatus.CLOSED) {
                auditClientHelper.logAudit(
                        "INCIDENT_CLOSED",
                        "incident-service",
                        "INCIDENT",
                        String.valueOf(updated.getIncidentId()),
                        String.format("closedAt=%s", updated.getClosedAt())
                );
            }
        }

        if (notificationClientHelper != null) {
            String notifType;
            String priority;
            if (newStatus == IncidentStatus.RESOLVED) {
                notifType = "INCIDENT_STATUS_CHANGED";
                priority = "MEDIUM";
            } else if (newStatus == IncidentStatus.CLOSED) {
                notifType = "INCIDENT_STATUS_CHANGED";
                priority = "LOW";
            } else {
                notifType = "INCIDENT_STATUS_CHANGED";
                priority = "HIGH";
            }
            notificationClientHelper.broadcastToAdmins(
                    notifType,
                    String.format("Incident #%d Status Changed", updated.getIncidentId()),
                    String.format("Incident #%d at %s changed from %s to %s",
                            updated.getIncidentId(), updated.getLocation(), oldStatus, newStatus),
                    priority,
                    updated.getIncidentId()
            );
        }

        return IncidentResponse.fromEntity(updated);
    }

    public void deleteIncident(Long id) {
        Incident incident = incidentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Incident not found with ID: " + id));

        if (incident.getStatus() == IncidentStatus.ACTIVE) {
            throw new ConflictException("ACTIVE incident cannot be deleted");
        }

        incidentHistoryRepository.deleteByIncidentId(id);
        incidentRepository.delete(incident);

        if (auditClientHelper != null) {
            auditClientHelper.logAudit(
                    "INCIDENT_DELETED",
                    "incident-service",
                    "INCIDENT",
                    String.valueOf(id),
                    String.format("incidentId=%d, status=%s", id, incident.getStatus())
            );
        }
    }

    @Transactional(readOnly = true)
    public Page<IncidentResponse> searchIncidents(IncidentStatus status, Severity severity,
                                                  Priority priority, String location,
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

        Specification<Incident> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (severity != null) {
                predicates.add(cb.equal(root.get("severity"), severity));
            }
            if (priority != null) {
                predicates.add(cb.equal(root.get("priority"), priority));
            }
            if (location != null && !location.trim().isEmpty()) {
                predicates.add(cb.like(cb.lower(root.get("location")), "%" + location.trim().toLowerCase() + "%"));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        return incidentRepository.findAll(spec, pageable).map(IncidentResponse::fromEntity);
    }

    @Transactional(readOnly = true)
    public List<IncidentHistoryResponse> getIncidentHistory(Long incidentId) {
        if (!incidentRepository.existsById(incidentId)) {
            throw new ResourceNotFoundException("Incident not found with ID: " + incidentId);
        }
        return incidentHistoryRepository.findByIncidentIdOrderByChangedAtDesc(incidentId).stream()
                .map(IncidentHistoryResponse::fromEntity)
                .collect(Collectors.toList());
    }

    private String getCurrentUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal())) {
            return auth.getName();
        }
        return "SYSTEM";
    }

    private String normalizeSortProperty(String sortBy) {
        if (sortBy == null || sortBy.trim().isEmpty()) {
            return "createdAt";
        }
        String field = sortBy.trim();
        if ("id".equalsIgnoreCase(field)) {
            return "incidentId";
        }
        Set<String> allowedFields = Set.of(
                "incidentId", "location", "description", "severity", "priority",
                "status", "createdAt", "updatedAt", "resolvedAt", "closedAt"
        );
        for (String allowed : allowedFields) {
            if (allowed.equalsIgnoreCase(field)) {
                return allowed;
            }
        }
        return "createdAt";
    }
}
