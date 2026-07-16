package org.example.touristrouteplanner.datastructures.response;

import org.example.touristrouteplanner.models.PathType;

import java.util.List;

/**
 * Unified response for both unoptimized LocationSets and optimized Paths
 */
public record PathVO(
        Integer id,
        String name,
        PathType travelMode,
        boolean isOptimized,
        Integer locationSetId,
        List<LocationVO> locations,
        Integer totalDistanceMeters,
        Integer totalDurationSeconds,
        List<PathSegmentVO> segments
) {
    // Constructor for unoptimized LocationSet
    public static PathVO fromLocationSet(LocationSetVO locationSet, PathType travelMode) {
        return new PathVO(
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
    public static PathVO fromPath(ShowPathDto path, Integer locationSetId, List<LocationVO> locations) {
        return new PathVO(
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

