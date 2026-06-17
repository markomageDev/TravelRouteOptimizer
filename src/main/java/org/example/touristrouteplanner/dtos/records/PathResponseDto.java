package org.example.touristrouteplanner.dtos.records;

import org.example.touristrouteplanner.dtos.CityHotelsDto;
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
        List<PathSegmentDto> segments,
        List<CityHotelsDto> hotels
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
                path.segments(),
                null
        );
    }

    // Constructor for optimized Path with hotels
    public static PathResponseDto fromPathWithHotels(ShowPathDto path, Integer locationSetId, List<ShowLocationDto> locations, List<CityHotelsDto> hotels) {
        return new PathResponseDto(
                path.id(),
                path.name(),
                path.travelMode(),
                true,
                locationSetId,
                locations,
                path.totalDistanceMeters(),
                path.totalDurationSeconds(),
                path.segments(),
                hotels
        );
    }
}

