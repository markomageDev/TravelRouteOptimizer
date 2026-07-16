package org.example.touristrouteplanner.controllers;

import org.example.touristrouteplanner.datastructures.auth.LoginUserDto;
import org.example.touristrouteplanner.datastructures.auth.RegisterUserDto;
import org.example.touristrouteplanner.exceptions.AuthenticationFailedException;
import org.example.touristrouteplanner.security.JwtService;
import org.example.touristrouteplanner.services.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = AuthController.class)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        // Setup mock behavior for userService and jwtService if needed
    }

    @Test
    void testGetCurrentUserWithInvalidAuthHeader() throws Exception {
        // Act & Assert
        mockMvc.perform(get("/auth/me")
                .header("Authorization", "InvalidHeader"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void testGetCurrentUserWithUserNotFound() throws Exception {
        // Arrange
        when(jwtService.extractSubject("jwt_token_123")).thenReturn("nonexistent");
        when(userService.getByUsername("nonexistent"))
                .thenThrow(new AuthenticationFailedException("user not found"));

        // Act & Assert
        mockMvc.perform(get("/auth/me")
                .header("Authorization", "Bearer jwt_token_123"))
                .andExpect(status().isUnauthorized());
    }
}



