package com.emergency.response.client;

import com.emergency.response.client.dto.IncidentDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "INCIDENT-SERVICE")
public interface IncidentClient {

    @GetMapping("/api/incidents/{id}")
    IncidentDto getIncidentById(@PathVariable("id") Long id);
}
