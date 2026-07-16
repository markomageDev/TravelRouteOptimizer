package org.example.touristrouteplanner.controllers;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.touristrouteplanner.datastructures.auth.JwtResponseDto;
import org.example.touristrouteplanner.datastructures.auth.LoginUserDto;
import org.example.touristrouteplanner.datastructures.response.ShowUserDto;
import org.example.touristrouteplanner.datastructures.auth.RegisterUserDto;
import org.example.touristrouteplanner.security.JwtService;
import org.example.touristrouteplanner.exceptions.AuthenticationFailedException;
import org.example.touristrouteplanner.services.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RequiredArgsConstructor
@RestController
@RequestMapping("/auth")
public class AuthController {
    private final UserService userService;
    private final JwtService jwtService;

    @PostMapping("/register")
    public ResponseEntity<JwtResponseDto> register(
            @Valid @RequestBody RegisterUserDto dto
    ) {
        userService.register(dto);
        String token = jwtService.generate(dto.username());
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(new JwtResponseDto(token));
    }

    @PostMapping("/login")
    public ResponseEntity<JwtResponseDto> login(
            @Valid @RequestBody LoginUserDto dto
    ) {
        String token = userService.login(dto);
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(new JwtResponseDto(token));
    }

    @GetMapping("/me")
    public ResponseEntity<ShowUserDto> getCurrentUser(
            @RequestHeader("Authorization") String authHeader
    ) {
        String username = extractUsernameFromAuthHeader(authHeader);
        return ResponseEntity.ok(userService.getByUsername(username));
    }

    private String extractUsernameFromAuthHeader(String authHeader) {
        if (!authHeader.startsWith("Bearer ")) {
            throw new AuthenticationFailedException("Invalid authorization header");
        }
        String token = authHeader.substring(7);
        return jwtService.extractSubject(token);
    }
}