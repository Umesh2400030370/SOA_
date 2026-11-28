package com.emergency.response.allocation;

import com.emergency.response.client.dto.ResourceDto;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Component
public class DefaultResourceSelectionStrategy implements ResourceSelectionStrategy {

    /**
     * Deterministic resource selection strategy:
     * Priority:
     * 1. AVAILABLE status
     * 2. Matching resource type
     * 3. Matching location (exact match preferred over non-matching)
     * 4. Oldest available resource (earliest lastAvailableAt, or createdAt if lastAvailableAt is null)
     * 5. Resource ID as final deterministic tie-breaker (lowest ID)
     */
    @Override
    public Optional<ResourceDto> selectResource(List<ResourceDto> availableResources, String requiredType, String targetLocation) {
        if (availableResources == null || availableResources.isEmpty() || requiredType == null) {
            return Optional.empty();
        }

        // 1 & 2. Filter: must be AVAILABLE and matching requiredType
        List<ResourceDto> filtered = availableResources.stream()
                .filter(r -> r != null && "AVAILABLE".equalsIgnoreCase(r.getAvailability()))
                .filter(r -> requiredType.equalsIgnoreCase(r.getType()))
                .toList();

        if (filtered.isEmpty()) {
            return Optional.empty();
        }

        // 3, 4, 5. Deterministic selection
        return filtered.stream().min((r1, r2) -> {
            // Priority 3: Exact location matching
            boolean r1LocMatch = isLocationMatch(r1.getLocation(), targetLocation);
            boolean r2LocMatch = isLocationMatch(r2.getLocation(), targetLocation);
            if (r1LocMatch != r2LocMatch) {
                return r1LocMatch ? -1 : 1;
            }

            // Priority 4: Oldest available resource (earliest timestamp first)
            LocalDateTime t1 = r1.getLastAvailableAt() != null ? r1.getLastAvailableAt() : r1.getCreatedAt();
            LocalDateTime t2 = r2.getLastAvailableAt() != null ? r2.getLastAvailableAt() : r2.getCreatedAt();
            if (t1 != null && t2 != null) {
                int cmp = t1.compareTo(t2);
                if (cmp != 0) {
                    return cmp;
                }
            } else if (t1 != null) {
                return -1;
            } else if (t2 != null) {
                return 1;
            }

            // Priority 5: Lowest resource ID
            Long id1 = r1.getResourceId() != null ? r1.getResourceId() : Long.MAX_VALUE;
            Long id2 = r2.getResourceId() != null ? r2.getResourceId() : Long.MAX_VALUE;
            return Long.compare(id1, id2);
        });
    }

    private boolean isLocationMatch(String resourceLocation, String targetLocation) {
        if (resourceLocation == null || targetLocation == null) {
            return false;
        }
        return resourceLocation.trim().equalsIgnoreCase(targetLocation.trim());
    }
}
