package com.emergency.resource.service;

import com.emergency.resource.dto.AvailabilityUpdateRequest;
import com.emergency.resource.dto.ResourceHistoryResponse;
import com.emergency.resource.dto.ResourceRequest;
import com.emergency.resource.dto.ResourceResponse;
import com.emergency.resource.exception.ConflictException;
import com.emergency.resource.exception.InvalidAvailabilityTransitionException;
import com.emergency.resource.exception.ResourceNotFoundException;
import com.emergency.resource.model.AvailabilityStatus;
import com.emergency.resource.model.Resource;
import com.emergency.resource.model.ResourceHistory;
import com.emergency.resource.model.ResourceType;
import com.emergency.resource.repository.ResourceHistoryRepository;
import com.emergency.resource.repository.ResourceRepository;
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
public class ResourceService {

    private final ResourceRepository resourceRepository;
    private final ResourceHistoryRepository resourceHistoryRepository;
    private final com.emergency.resource.client.AuditClientHelper auditClientHelper;
    private final com.emergency.resource.client.NotificationClientHelper notificationClientHelper;

    public ResourceService(ResourceRepository resourceRepository, ResourceHistoryRepository resourceHistoryRepository) {
        this(resourceRepository, resourceHistoryRepository, null, null);
    }

    @org.springframework.beans.factory.annotation.Autowired
    public ResourceService(ResourceRepository resourceRepository,
                           ResourceHistoryRepository resourceHistoryRepository,
                           @org.springframework.beans.factory.annotation.Autowired(required = false) com.emergency.resource.client.AuditClientHelper auditClientHelper,
                           @org.springframework.beans.factory.annotation.Autowired(required = false) com.emergency.resource.client.NotificationClientHelper notificationClientHelper) {
        this.resourceRepository = resourceRepository;
        this.resourceHistoryRepository = resourceHistoryRepository;
        this.auditClientHelper = auditClientHelper;
        this.notificationClientHelper = notificationClientHelper;
    }

    public ResourceResponse createResource(ResourceRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Request body cannot be null");
        }
        if (request.getType() == null) {
            throw new IllegalArgumentException("Resource type is required");
        }
        if (request.getLocation() == null || request.getLocation().trim().isEmpty()) {
            throw new IllegalArgumentException("Location is required");
        }

        Resource resource = new Resource();
        resource.setType(request.getType());
        resource.setLocation(request.getLocation().trim());
        resource.setAvailability(AvailabilityStatus.AVAILABLE);
        resource.setCreatedAt(LocalDateTime.now());
        resource.setUpdatedAt(LocalDateTime.now());
        resource.setLastAvailableAt(LocalDateTime.now());

        Resource saved = resourceRepository.save(resource);

        String changedBy = getCurrentUsername();
        resourceHistoryRepository.save(new ResourceHistory(
                saved.getResourceId(),
                null,
                AvailabilityStatus.AVAILABLE,
                changedBy,
                "CREATED"
        ));

        if (auditClientHelper != null) {
            auditClientHelper.logAudit(
                    "RESOURCE_CREATED",
                    "resource-service",
                    "RESOURCE",
                    String.valueOf(saved.getResourceId()),
                    String.format("type=%s, location=%s, availability=%s",
                            saved.getType(), saved.getLocation(), saved.getAvailability())
            );
        }

        if (notificationClientHelper != null) {
            notificationClientHelper.broadcastToAdmins(
                    "RESOURCE_ALLOCATED",
                    "New Resource Registered",
                    String.format("Resource #%d (%s) registered at %s",
                            saved.getResourceId(), saved.getType(), saved.getLocation()),
                    "LOW",
                    saved.getResourceId()
            );
        }

        return ResourceResponse.fromEntity(saved);
    }

    @Transactional(readOnly = true)
    public List<ResourceResponse> getAllResources() {
        return resourceRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt")).stream()
                .map(ResourceResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public ResourceResponse getResourceById(Long id) {
        Resource resource = resourceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Resource not found with ID: " + id));
        return ResourceResponse.fromEntity(resource);
    }

    public ResourceResponse updateResourceMetadata(Long id, ResourceRequest request) {
        Resource resource = resourceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Resource not found with ID: " + id));

        if (request.getType() != null) {
            resource.setType(request.getType());
        }
        if (request.getLocation() != null && !request.getLocation().trim().isEmpty()) {
            resource.setLocation(request.getLocation().trim());
        }

        resource.setUpdatedAt(LocalDateTime.now());
        Resource updated = resourceRepository.save(resource);

        if (auditClientHelper != null) {
            auditClientHelper.logAudit(
                    "RESOURCE_METADATA_UPDATED",
                    "resource-service",
                    "RESOURCE",
                    String.valueOf(updated.getResourceId()),
                    String.format("type=%s, location=%s, availability=%s",
                            updated.getType(), updated.getLocation(), updated.getAvailability())
            );
        }

        return ResourceResponse.fromEntity(updated);
    }

    public ResourceResponse updateAvailability(Long id, AvailabilityUpdateRequest request) {
        if (request == null || request.getAvailability() == null) {
            throw new IllegalArgumentException("Availability status is required");
        }

        Resource resource = resourceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Resource not found with ID: " + id));

        AvailabilityStatus oldStatus = resource.getAvailability();
        AvailabilityStatus newStatus = request.getAvailability();

        if (!oldStatus.canTransitionTo(newStatus)) {
            throw new InvalidAvailabilityTransitionException(
                    String.format("Invalid availability transition from %s to %s", oldStatus, newStatus)
            );
        }

        String reason = determineReason(oldStatus, newStatus);

        if (newStatus == AvailabilityStatus.DISPATCHED) {
            resource.setLastDispatchedAt(LocalDateTime.now());
        } else if (newStatus == AvailabilityStatus.AVAILABLE) {
            resource.setLastAvailableAt(LocalDateTime.now());
        }

        resource.setAvailability(newStatus);
        resource.setUpdatedAt(LocalDateTime.now());
        Resource updated = resourceRepository.save(resource);

        String changedBy = getCurrentUsername();
        resourceHistoryRepository.save(new ResourceHistory(
                updated.getResourceId(),
                oldStatus,
                newStatus,
                changedBy,
                reason
        ));

        if (auditClientHelper != null) {
            auditClientHelper.logAudit(
                    "AVAILABILITY_TRANSITION",
                    "resource-service",
                    "RESOURCE",
                    String.valueOf(updated.getResourceId()),
                    String.format("from=%s, to=%s, reason=%s", oldStatus, newStatus, reason)
            );
        }

        return ResourceResponse.fromEntity(updated);
    }

    public void deleteResource(Long id) {
        Resource resource = resourceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Resource not found with ID: " + id));

        if (resource.getAvailability() == AvailabilityStatus.DISPATCHED) {
            throw new ConflictException("DISPATCHED resource cannot be deleted");
        }

        resourceHistoryRepository.deleteByResourceId(id);
        resourceRepository.delete(resource);

        if (auditClientHelper != null) {
            auditClientHelper.logAudit(
                    "RESOURCE_DELETED",
                    "resource-service",
                    "RESOURCE",
                    String.valueOf(id),
                    String.format("resourceId=%d, type=%s, availability=%s", id, resource.getType(), resource.getAvailability())
            );
        }
    }

    @Transactional(readOnly = true)
    public Page<ResourceResponse> searchResources(ResourceType type, AvailabilityStatus availability,
                                                  String location, int page, int size,
                                                  String sortBy, String sortDirection) {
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

        Specification<Resource> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (type != null) {
                predicates.add(cb.equal(root.get("type"), type));
            }
            if (availability != null) {
                predicates.add(cb.equal(root.get("availability"), availability));
            }
            if (location != null && !location.trim().isEmpty()) {
                predicates.add(cb.like(cb.lower(root.get("location")), "%" + location.trim().toLowerCase() + "%"));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        return resourceRepository.findAll(spec, pageable).map(ResourceResponse::fromEntity);
    }

    @Transactional(readOnly = true)
    public List<ResourceResponse> getAvailableResources(ResourceType type, String location) {
        Specification<Resource> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("availability"), AvailabilityStatus.AVAILABLE));

            if (type != null) {
                predicates.add(cb.equal(root.get("type"), type));
            }
            if (location != null && !location.trim().isEmpty()) {
                predicates.add(cb.like(cb.lower(root.get("location")), "%" + location.trim().toLowerCase() + "%"));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        return resourceRepository.findAll(spec, Sort.by(Sort.Direction.DESC, "createdAt")).stream()
                .map(ResourceResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<ResourceHistoryResponse> getResourceHistory(Long resourceId) {
        if (!resourceRepository.existsById(resourceId)) {
            throw new ResourceNotFoundException("Resource not found with ID: " + resourceId);
        }
        return resourceHistoryRepository.findByResourceIdOrderByChangedAtDesc(resourceId).stream()
                .map(ResourceHistoryResponse::fromEntity)
                .collect(Collectors.toList());
    }

    private String determineReason(AvailabilityStatus oldStatus, AvailabilityStatus newStatus) {
        if (newStatus == AvailabilityStatus.DISPATCHED) {
            return "DISPATCHED";
        }
        if (newStatus == AvailabilityStatus.AVAILABLE) {
            return oldStatus == AvailabilityStatus.DISPATCHED ? "RELEASED" : "AVAILABLE";
        }
        if (newStatus == AvailabilityStatus.MAINTENANCE) {
            return "MAINTENANCE";
        }
        if (newStatus == AvailabilityStatus.OFF_DUTY) {
            return "OFF_DUTY";
        }
        return "MANUAL_UPDATE";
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
            return "resourceId";
        }
        Set<String> allowedFields = Set.of(
                "resourceId", "type", "availability", "location",
                "createdAt", "updatedAt", "lastDispatchedAt", "lastAvailableAt"
        );
        for (String allowed : allowedFields) {
            if (allowed.equalsIgnoreCase(field)) {
                return allowed;
            }
        }
        return "createdAt";
    }
}
