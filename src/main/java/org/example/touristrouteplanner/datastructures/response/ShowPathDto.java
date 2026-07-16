package org.example.touristrouteplanner.datastructures.response;

import org.example.touristrouteplanner.datastructures.PathSegmentDto;
import org.example.touristrouteplanner.models.PathType;

import java.util.List;

public record ShowPathDto (
        Integer             id,
        ShowUserDto         showUserDto,
        String              name,
        PathType            travelMode,
        boolean             isFavourite,
        Integer             totalDistanceMeters,
        Integer             totalDurationSeconds,
        List<PathSegmentDto> segments
) {
}
