package org.example.touristrouteplanner.dtos.records;

public record LocationWithHotelsDto(
        Integer id,
        String fullAddress,
        String locality,
        String country,
        boolean searchHotels
) {
}

