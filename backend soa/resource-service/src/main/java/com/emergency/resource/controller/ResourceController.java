package com.emergency.resource.controller;

import com.emergency.resource.dto.AvailabilityUpdateRequest;
import com.emergency.resource.dto.ResourceHistoryResponse;
import com.emergency.resource.dto.ResourceRequest;
import com.emergency.resource.dto.ResourceResponse;
import com.emergency.resource.model.AvailabilityStatus;
import com.emergency.resource.model.ResourceType;
import com.emergency.resource.service.ResourceService;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/resources")
public class ResourceController {

    private final ResourceService resourceService;

    public ResourceController(ResourceService resourceService) {
        this.resourceService = resourceService;
    }

    @PostMapping
    public ResponseEntity<ResourceResponse> createResource(@RequestBody ResourceRequest request) {
        ResourceResponse response = resourceService.createResource(request);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping
    public ResponseEntity<List<ResourceResponse>> getAllResources() {
        List<ResourceResponse> resources = resourceService.getAllResources();
        return ResponseEntity.ok(resources);
    }

    @GetMapping("/search")
    public ResponseEntity<Page<ResourceResponse>> searchResources(
            @RequestParam(required = false) ResourceType type,
            @RequestParam(required = false) AvailabilityStatus availability,
            @RequestParam(required = false) String location,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDirection) {
        Page<ResourceResponse> results = resourceService.searchResources(
                type, availability, location, page, size, sortBy, sortDirection);
        return ResponseEntity.ok(results);
    }

    @GetMapping("/available")
    public ResponseEntity<List<ResourceResponse>> getAvailableResources(
            @RequestParam(required = false) ResourceType type,
            @RequestParam(required = false) String location) {
        List<ResourceResponse> results = resourceService.getAvailableResources(type, location);
        return ResponseEntity.ok(results);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ResourceResponse> getResourceById(@PathVariable Long id) {
        ResourceResponse resource = resourceService.getResourceById(id);
        return ResponseEntity.ok(resource);
    }

    @GetMapping("/{id}/history")
    public ResponseEntity<List<ResourceHistoryResponse>> getResourceHistory(@PathVariable Long id) {
        List<ResourceHistoryResponse> history = resourceService.getResourceHistory(id);
        return ResponseEntity.ok(history);
    }

    @PutMapping("/{id}")
    public ResponseEntity<ResourceResponse> updateResourceMetadata(@PathVariable Long id,
                                                                   @RequestBody ResourceRequest request) {
        ResourceResponse updated = resourceService.updateResourceMetadata(id, request);
        return ResponseEntity.ok(updated);
    }

    @PutMapping("/{id}/availability")
    public ResponseEntity<ResourceResponse> updateAvailability(@PathVariable Long id,
                                                               @RequestBody AvailabilityUpdateRequest request) {
        ResourceResponse updated = resourceService.updateAvailability(id, request);
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteResource(@PathVariable Long id) {
        resourceService.deleteResource(id);
        return ResponseEntity.noContent().build();
    }
}

