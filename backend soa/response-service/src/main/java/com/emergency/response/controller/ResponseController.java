package com.emergency.response.controller;

import com.emergency.response.dto.AllocationRequest;
import com.emergency.response.dto.AllocationResponseDTO;
import com.emergency.response.dto.CreateResponseRequest;
import com.emergency.response.dto.ResponseDTO;
import com.emergency.response.dto.ResponseHistoryResponse;
import com.emergency.response.dto.ResponseStatusUpdateRequest;
import com.emergency.response.model.ResponseStatus;
import com.emergency.response.service.AllocationService;
import com.emergency.response.service.ResponseService;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/responses")
public class ResponseController {

    private final ResponseService responseService;
    private final AllocationService allocationService;

    public ResponseController(ResponseService responseService, AllocationService allocationService) {
        this.responseService = responseService;
        this.allocationService = allocationService;
    }

    @PostMapping
    public ResponseEntity<ResponseDTO> createResponse(@RequestBody CreateResponseRequest request) {
        ResponseDTO response = responseService.createResponse(request);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @PostMapping("/allocate/{incidentId}")
    public ResponseEntity<AllocationResponseDTO> allocateResource(
            @PathVariable Long incidentId,
            @RequestBody(required = false) AllocationRequest request) {
        AllocationResponseDTO response = allocationService.allocateResourceForIncident(incidentId, request);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping
    public ResponseEntity<List<ResponseDTO>> getAllResponses() {
        List<ResponseDTO> responses = responseService.getAllResponses();
        return ResponseEntity.ok(responses);
    }

    @GetMapping("/search")
    public ResponseEntity<Page<ResponseDTO>> searchResponses(
            @RequestParam(required = false) Long incidentId,
            @RequestParam(required = false) Long resourceId,
            @RequestParam(required = false) ResponseStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDirection) {
        Page<ResponseDTO> results = responseService.searchResponses(
                incidentId, resourceId, status, page, size, sortBy, sortDirection);
        return ResponseEntity.ok(results);
    }

    @GetMapping("/incident/{incidentId}")
    public ResponseEntity<List<ResponseDTO>> getResponsesByIncidentId(@PathVariable Long incidentId) {
        List<ResponseDTO> responses = responseService.getResponsesByIncidentId(incidentId);
        return ResponseEntity.ok(responses);
    }

    @GetMapping("/resource/{resourceId}")
    public ResponseEntity<List<ResponseDTO>> getResponsesByResourceId(@PathVariable Long resourceId) {
        List<ResponseDTO> responses = responseService.getResponsesByResourceId(resourceId);
        return ResponseEntity.ok(responses);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ResponseDTO> getResponseById(@PathVariable Long id) {
        ResponseDTO response = responseService.getResponseById(id);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<ResponseDTO> updateResponseStatus(
            @PathVariable Long id,
            @RequestBody ResponseStatusUpdateRequest request) {
        ResponseDTO updated = responseService.updateResponseStatus(id, request);
        return ResponseEntity.ok(updated);
    }

    @GetMapping("/{id}/history")
    public ResponseEntity<List<ResponseHistoryResponse>> getResponseHistory(@PathVariable Long id) {
        List<ResponseHistoryResponse> history = responseService.getResponseHistory(id);
        return ResponseEntity.ok(history);
    }
}
