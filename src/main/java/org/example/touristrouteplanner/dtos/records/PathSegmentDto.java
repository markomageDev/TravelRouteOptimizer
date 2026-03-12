package org.example.touristrouteplanner.dtos.records;

import org.example.touristrouteplanner.models.PathType;

public record PathSegmentDto(
        Integer id,
        ShowLocationDto startLocation,
        ShowLocationDto endLocation,
        PathType travelMode,
        Integer distanceMeters,
        Integer durationSeconds
) {}
