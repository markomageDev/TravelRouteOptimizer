package org.example.touristrouteplanner.datastructures.response;

import java.util.List;

public record ShowLocationSetDto(
        Integer id,
        String name,
        List<ShowLocationDto> locations
) {}

