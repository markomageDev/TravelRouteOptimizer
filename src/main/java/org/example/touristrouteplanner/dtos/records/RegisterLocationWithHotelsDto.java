package org.example.touristrouteplanner.dtos.records;

import jakarta.validation.constraints.NotBlank;

public record RegisterLocationWithHotelsDto(
        @NotBlank(message = "Address cannot be blank")
        String address,

        @NotBlank(message = "City/Locality cannot be blank")
        String locality,

        @NotBlank(message = "Country cannot be blank")
        String country,
        
        boolean searchHotels
) {
}

