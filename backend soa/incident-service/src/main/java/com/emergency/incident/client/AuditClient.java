package com.emergency.incident.client;

import com.emergency.incident.client.dto.CreateAuditRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = "AUDIT-SERVICE")
public interface AuditClient {

    @PostMapping("/api/audits")
    void createAudit(
            @RequestBody CreateAuditRequest request,
            @RequestHeader(value = "Authorization", required = false) String token,
            @RequestHeader(value = "X-Correlation-ID", required = false) String correlationId
    );
}
