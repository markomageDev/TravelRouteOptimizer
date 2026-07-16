package org.example.touristrouteplanner.datastructures.register;

import jakarta.validation.constraints.NotBlank;

public record CreateLocationDto(
        @NotBlank(message = "Address cannot be blank")
        String address,

        @NotBlank(message = "City/Locality cannot be blank")
        String locality,

        @NotBlank(message = "Country cannot be blank")
        String country
) {
}
