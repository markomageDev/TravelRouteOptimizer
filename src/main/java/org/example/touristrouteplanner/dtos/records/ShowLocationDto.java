package org.example.touristrouteplanner.dtos.records;

public record ShowLocationDto(
        Integer id,
        String address,
        String locality,
        String country,
        String fullAddress,  // Computed from address, locality, country
        boolean favourite,
        boolean searchHotels  // Flag indicating if hotels should be searched for this location
) {}

