package org.example.touristrouteplanner.dtos.records;

import org.example.touristrouteplanner.models.PathType;

import java.util.List;

public record ShowPathDto (
        Integer id,
        ShowUserDto showUserDto,
        String name,
        PathType travelMode,
        boolean isFavourite,
        Integer totalDistanceMeters,
        Integer totalDurationSeconds,
        List<PathSegmentDto> segments
){}
