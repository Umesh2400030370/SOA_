package com.emergency.audit.controller;

import com.emergency.audit.dto.AuditLogResponse;
import com.emergency.audit.dto.CreateAuditRequest;
import com.emergency.audit.service.AuditService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/audits")
public class AuditController {

    private final AuditService auditService;

    public AuditController(AuditService auditService) {
        this.auditService = auditService;
    }

    @PostMapping
    public ResponseEntity<AuditLogResponse> createAudit(
            @RequestBody CreateAuditRequest request,
            @RequestHeader(value = "X-Correlation-ID", required = false) String correlationHeader,
            HttpServletRequest servletRequest) {
        String clientIp = servletRequest != null ? servletRequest.getRemoteAddr() : null;
        AuditLogResponse response = auditService.createAudit(request, clientIp, correlationHeader);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping
    public ResponseEntity<Page<AuditLogResponse>> searchAudits(
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String serviceName,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String entityType,
            @RequestParam(required = false) String entityId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "timestamp") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDirection) {
        Page<AuditLogResponse> results = auditService.searchAudits(
                username, serviceName, action, entityType, entityId, from, to, page, size, sortBy, sortDirection);
        return ResponseEntity.ok(results);
    }

    @GetMapping("/{id}")
    public ResponseEntity<AuditLogResponse> getAuditById(@PathVariable Long id) {
        AuditLogResponse response = auditService.getAuditById(id);
        return ResponseEntity.ok(response);
    }
}
