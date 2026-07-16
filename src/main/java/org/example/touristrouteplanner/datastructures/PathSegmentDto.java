package org.example.touristrouteplanner.datastructures;

import org.example.touristrouteplanner.datastructures.response.ShowLocationDto;
import org.example.touristrouteplanner.models.PathType;

public record PathSegmentDto(
        Integer id,
        ShowLocationDto startLocation,
        ShowLocationDto endLocation,
        PathType travelMode,
        Integer distanceMeters,
        Integer durationSeconds
) {}
