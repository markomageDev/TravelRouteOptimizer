package org.example.touristrouteplanner.datastructures.auth;
import jakarta.validation.constraints.*;

public record RegisterUserDto (
        @Email(message = "Email must be valid")
        @NotBlank(message = "Email is required")
        String email,

        @NotBlank(message = "Username is required")
        @Pattern(
                regexp = "^[a-zA-Z0-9_]+$",
                message = "Username can only contain letters, numbers, and underscores")
        @Size(min = 5, max = 15, message = "Username must be between 5 and 15 characters")
        String username,

        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 15, message = "Password must be between 8 and 15 characters")
        @Pattern(regexp = ".*[a-z].*", message = "Password must contain a lowercase letter")
        @Pattern(regexp = ".*[A-Z].*", message = "Password must contain an uppercase letter")
        @Pattern(regexp = ".*\\d.*", message = "Password must contain a digit")
        @Pattern(
                regexp = ".*[!@#$%\\-_?&*].*",
                message = "Password must contain at least one special character (! @ # $ % - _ ? & *)"
        )
        @Pattern(regexp = ".*\\S.*", message = "Password must not contain whitespace")
        String password
) {
}
