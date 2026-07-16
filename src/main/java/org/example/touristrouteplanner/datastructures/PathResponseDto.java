package org.example.touristrouteplanner.datastructures;

import org.example.touristrouteplanner.datastructures.response.ShowLocationDto;
import org.example.touristrouteplanner.datastructures.response.ShowLocationSetDto;
import org.example.touristrouteplanner.datastructures.response.ShowPathDto;
import org.example.touristrouteplanner.models.PathType;

import java.util.List;

/**
 * Unified response for both unoptimized LocationSets and optimized Paths
 */
public record PathResponseDto(
        Integer id,
        String name,
        PathType travelMode,
        boolean isOptimized,
        Integer locationSetId,
        List<ShowLocationDto> locations,
        Integer totalDistanceMeters,
        Integer totalDurationSeconds,
        List<PathSegmentDto> segments
) {
    // Constructor for unoptimized LocationSet
    public static PathResponseDto fromLocationSet(ShowLocationSetDto locationSet, PathType travelMode) {
        return new PathResponseDto(
                locationSet.id(),
                locationSet.name(),
                travelMode,
                false,
                null,
                locationSet.locations(),
                null,
                null,
                null
        );
    }

    // Constructor for optimized Path
    public static PathResponseDto fromPath(ShowPathDto path, Integer locationSetId, List<ShowLocationDto> locations) {
        return new PathResponseDto(
                path.id(),
                path.name(),
                path.travelMode(),
                true,
                locationSetId,
                locations,
                path.totalDistanceMeters(),
                path.totalDurationSeconds(),
                path.segments()
        );
    }
}

