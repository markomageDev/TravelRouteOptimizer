package org.example.touristrouteplanner.datastructures.dto;

/**
 * Represents a geocoding result from Pelias with structured address components
 */
public record GeocodeHit(
        double lon,
        double lat,
        String street,
        String locality,
        String country,
        String gid
) {
}
