package com.emergency.response.allocation;

import com.emergency.response.client.dto.ResourceDto;

import java.util.List;
import java.util.Optional;

public interface ResourceSelectionStrategy {
    Optional<ResourceDto> selectResource(List<ResourceDto> availableResources, String requiredType, String targetLocation);
}
