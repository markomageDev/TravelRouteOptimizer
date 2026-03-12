package org.example.touristrouteplanner.dtos;

import jakarta.validation.constraints.*;
import lombok.Data;
import org.example.touristrouteplanner.models.PathType;

@Data
public class CreatePathDto {
    @NotBlank(message = "Name of the path cannot be blank")
    private String name;

    @NotNull(message = "Travel mode must be specified")
    @Pattern(regexp = "WALKING|DRIVING|BICYCLING",
             flags = Pattern.Flag.CASE_INSENSITIVE,
             message = "Travel mode must be one of: WALKING, DRIVING, BICYCLING")
    private String travelMode;
}
