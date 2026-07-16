package org.example.touristrouteplanner.controllers;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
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
    public ResponseEntity<Map<String, Object>> register(
            @Valid @RequestBody RegisterUserDto dto
    ) {
        ShowUserDto user = userService.register(dto);
        String token = jwtService.generate(dto.username());
        return ResponseEntity.status(HttpStatus.OK).body(Map.of("token", token, "user", user));
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, String>> login(
            @Valid @RequestBody LoginUserDto dto
    ) {
        String token = userService.login(dto);
        return ResponseEntity.ok(Map.of("token", token));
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