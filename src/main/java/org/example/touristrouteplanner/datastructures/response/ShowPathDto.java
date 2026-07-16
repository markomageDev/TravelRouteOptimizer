package org.example.touristrouteplanner.datastructures.response;

import org.example.touristrouteplanner.models.PathType;

import java.util.List;

public record ShowPathDto (
        Integer             id,
        UserVO userVO,
        String              name,
        PathType            travelMode,
        boolean             isFavourite,
        Integer             totalDistanceMeters,
        Integer             totalDurationSeconds,
        List<PathSegmentVO> segments
) {
}
