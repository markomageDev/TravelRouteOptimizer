package org.example.touristrouteplanner.datastructures.response;

public record ShowLocationDto(
        Integer id,
        String address,
        String locality,
        String country,
        String fullAddress,  // Computed from address, locality, country
        boolean favourite
) {}
