package org.example.touristrouteplanner.dtos.records;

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
) {}
