package com.emergency.audit.service;

import com.emergency.audit.dto.AuditLogResponse;
import com.emergency.audit.dto.CreateAuditRequest;
import com.emergency.audit.exception.ResourceNotFoundException;
import com.emergency.audit.model.AuditLog;
import com.emergency.audit.repository.AuditLogRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    public AuditService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional
    public AuditLogResponse createAudit(CreateAuditRequest request, String clientIp, String correlationHeader) {
        if (request == null) {
            throw new IllegalArgumentException("Audit request body cannot be null");
        }
        if (request.getAction() == null || request.getAction().trim().isEmpty()) {
            throw new IllegalArgumentException("action is required");
        }
        if (request.getServiceName() == null || request.getServiceName().trim().isEmpty()) {
            throw new IllegalArgumentException("serviceName is required");
        }
        if (request.getEntityType() == null || request.getEntityType().trim().isEmpty()) {
            throw new IllegalArgumentException("entityType is required");
        }
        if (request.getEntityId() == null || request.getEntityId().trim().isEmpty()) {
            throw new IllegalArgumentException("entityId is required");
        }

        // Resolve username and role from request or SecurityContext
        String username = resolveUsername(request.getUsername());
        String role = resolveRole(request.getUserRole());

        // Resolve correlation ID
        String correlationId = resolveCorrelationId(request.getCorrelationId(), correlationHeader);

        // Resolve IP address
        String ipAddress = (request.getIpAddress() != null && !request.getIpAddress().trim().isEmpty())
                ? request.getIpAddress().trim()
                : clientIp;

        AuditLog log = new AuditLog(
                LocalDateTime.now(),
                username,
                role,
                request.getAction().trim(),
                request.getServiceName().trim(),
                request.getEntityType().trim(),
                request.getEntityId().trim(),
                request.getDetails(),
                ipAddress,
                correlationId
        );

        AuditLog saved = auditLogRepository.save(log);
        return AuditLogResponse.fromEntity(saved);
    }

    @Transactional(readOnly = true)
    public Page<AuditLogResponse> searchAudits(String username, String serviceName, String action,
                                               String entityType, String entityId,
                                               LocalDateTime from, LocalDateTime to,
                                               int page, int size, String sortBy, String sortDirection) {
        if (page < 0) {
            page = 0;
        }
        if (size <= 0) {
            size = 20;
        } else if (size > 100) {
            size = 100;
        }

        String sortProperty = normalizeSortProperty(sortBy);
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDirection) ? Sort.Direction.ASC : Sort.Direction.DESC;
        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortProperty));

        Specification<AuditLog> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (username != null && !username.trim().isEmpty()) {
                predicates.add(cb.equal(cb.lower(root.get("username")), username.trim().toLowerCase()));
            }
            if (serviceName != null && !serviceName.trim().isEmpty()) {
                predicates.add(cb.equal(cb.upper(root.get("serviceName")), serviceName.trim().toUpperCase()));
            }
            if (action != null && !action.trim().isEmpty()) {
                predicates.add(cb.equal(cb.upper(root.get("action")), action.trim().toUpperCase()));
            }
            if (entityType != null && !entityType.trim().isEmpty()) {
                predicates.add(cb.equal(cb.upper(root.get("entityType")), entityType.trim().toUpperCase()));
            }
            if (entityId != null && !entityId.trim().isEmpty()) {
                predicates.add(cb.equal(root.get("entityId"), entityId.trim()));
            }
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("timestamp"), from));
            }
            if (to != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("timestamp"), to));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        return auditLogRepository.findAll(spec, pageable).map(AuditLogResponse::fromEntity);
    }

    @Transactional(readOnly = true)
    public AuditLogResponse getAuditById(Long id) {
        AuditLog log = auditLogRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Audit record not found with ID: " + id));
        return AuditLogResponse.fromEntity(log);
    }

    private String resolveUsername(String explicitUsername) {
        if (explicitUsername != null && !explicitUsername.trim().isEmpty()) {
            return explicitUsername.trim();
        }
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getName() != null && !auth.getName().trim().isEmpty() && !"anonymousUser".equals(auth.getName())) {
            return auth.getName();
        }
        return "SYSTEM";
    }

    private String resolveRole(String explicitRole) {
        if (explicitRole != null && !explicitRole.trim().isEmpty()) {
            return explicitRole.trim();
        }
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getAuthorities() != null && !auth.getAuthorities().isEmpty()) {
            return auth.getAuthorities().stream()
                    .map(GrantedAuthority::getAuthority)
                    .filter(a -> a.startsWith("ROLE_"))
                    .findFirst()
                    .map(a -> a.substring(5))
                    .orElse("SYSTEM");
        }
        return "SYSTEM";
    }

    private String resolveCorrelationId(String explicitId, String correlationHeader) {
        if (explicitId != null && !explicitId.trim().isEmpty()) {
            return explicitId.trim();
        }
        if (correlationHeader != null && !correlationHeader.trim().isEmpty()) {
            return correlationHeader.trim();
        }
        return UUID.randomUUID().toString();
    }

    private String normalizeSortProperty(String sortBy) {
        if (sortBy == null || sortBy.trim().isEmpty()) {
            return "timestamp";
        }
        String clean = sortBy.trim();
        return switch (clean) {
            case "id", "timestamp", "username", "userRole", "action", "serviceName",
                 "entityType", "entityId", "correlationId" -> clean;
            default -> "timestamp";
        };
    }
}
