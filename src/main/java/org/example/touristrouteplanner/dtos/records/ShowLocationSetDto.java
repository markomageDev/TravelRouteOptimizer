package org.example.touristrouteplanner.dtos.records;

import java.util.List;

public record ShowLocationSetDto(
        Integer id,
        String name,
        List<ShowLocationDto> locations
) {}

