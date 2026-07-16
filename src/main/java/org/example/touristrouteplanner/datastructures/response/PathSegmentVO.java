package org.example.touristrouteplanner.datastructures.response;

import org.example.touristrouteplanner.models.PathType;

public record PathSegmentVO(
        Integer id,
        LocationVO startLocation,
        LocationVO endLocation,
        PathType travelMode,
        Integer distanceMeters,
        Integer durationSeconds
) {
}
