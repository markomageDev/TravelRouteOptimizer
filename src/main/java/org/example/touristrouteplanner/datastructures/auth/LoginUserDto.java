package org.example.touristrouteplanner.datastructures.auth;
import jakarta.validation.constraints.*;

public record LoginUserDto (
        @NotBlank(message = "Username is required")
        String username,

        @NotBlank(message = "Password is required")
        String password
) {
}
