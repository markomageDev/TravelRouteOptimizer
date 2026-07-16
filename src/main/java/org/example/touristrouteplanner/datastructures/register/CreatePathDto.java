package org.example.touristrouteplanner.datastructures.register;

import jakarta.validation.constraints.*;

public record CreatePathDto (
        @NotBlank(message = "Name of the path cannot be blank")
        String name,

        @NotBlank(message = "Travel mode must be specified")
        @Pattern(
                regexp = "WALKING|DRIVING|BICYCLING",
                flags = Pattern.Flag.CASE_INSENSITIVE,
                message = "Travel mode must be one of: WALKING, DRIVING, BICYCLING")
        String travelMode
) {
}
