package com.emergency.response.client;

import com.emergency.response.client.dto.AvailabilityUpdateRequest;
import com.emergency.response.client.dto.ResourceDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(name = "RESOURCE-SERVICE")
public interface ResourceClient {

    @GetMapping("/api/resources/{id}")
    ResourceDto getResourceById(@PathVariable("id") Long id);

    @GetMapping("/api/resources/available")
    List<ResourceDto> getAvailableResources(@RequestParam(value = "type", required = false) String type,
                                            @RequestParam(value = "location", required = false) String location);

    @PutMapping("/api/resources/{id}/availability")
    ResourceDto updateAvailability(@PathVariable("id") Long id, @RequestBody AvailabilityUpdateRequest request);
}
