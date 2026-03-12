package org.example.touristrouteplanner.controllers;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.touristrouteplanner.dtos.*;
import org.example.touristrouteplanner.dtos.records.ShowUserDto;
import org.example.touristrouteplanner.security.JwtService;
import org.example.touristrouteplanner.exceptions.AuthenticationFailedException;
import org.example.touristrouteplanner.services.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Контролер аутентифікації/реєстрації.
 * Тут є endpoints для:
 *  - /auth/register (реєстрація)
 *  - /auth/login    (логін)
 *  - /auth/me       (отримати поточного користувача по токену)
 *
 * ВАЖЛИВО: логіку не змінював — лише додав українські коментарі.
 */
@RequiredArgsConstructor
@RestController
@RequestMapping("/auth")
public class AuthController {
    // Сервіс користувачів: реєстрація, логін, пошук користувача
    private final UserService userService;
    // Сервіс JWT: генеруємо токен та витягуємо username із токена
    private final JwtService jwtService;


    // Реєстрація нового користувача: валідуюємо dto, створюємо користувача, генеруємо токен і повертаємо все разом
    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> register(
            @Valid @RequestBody RegisterUserDto dto
    ) {
        // 1) Реєструємо користувача (зберігаємо в БД і повертаємо DTO для показу)
        ShowUserDto user = userService.register(dto);
        // 2) Генеруємо JWT (subject = username), щоб клієнт міг одразу авторизуватись
        String token = jwtService.generate(dto.getUsername());
        // 3) Відповідь 200 OK: віддаємо і токен, і дані користувача
        return ResponseEntity.ok(Map.of("token", token, "user", user));
    }


    // Логін: перевіряємо credentials (через UserService) і повертаємо токен
    @PostMapping("/login")
    public ResponseEntity<Map<String, String>> login(
            @Valid @RequestBody LoginUserDto dto
    ) {
        // 1) UserService перевіряє пароль/username і повертає JWT, якщо все ок
        String token = userService.login(dto);
        // 2) Відповідь 200 OK: віддаємо токен
        return ResponseEntity.ok(Map.of("token", token));
    }


    // Поточний користувач: читаємо Authorization: Bearer <token>, дістаємо username і повертаємо користувача
    @GetMapping("/me")
    public ResponseEntity<ShowUserDto> getCurrentUser(
            @RequestHeader("Authorization") String authHeader
    ) {
        // 1) Дістаємо username із заголовка Authorization (через JWT)
        String username = extractUsernameFromAuthHeader(authHeader);
        // 2) Беремо користувача з БД і повертаємо DTO
        return ResponseEntity.ok(userService.getByUsername(username));
    }


    // Допоміжний метод: перевіряє формат заголовка і витягує username із токена
    private String extractUsernameFromAuthHeader(String authHeader) {
        // Захист від неправильного формату (має починатись з "Bearer ")
        if (!authHeader.startsWith("Bearer ")) {
            throw new AuthenticationFailedException("Invalid authorization header");
        }
        // Відрізаємо префікс "Bearer " і лишаємо чистий токен
        String token = authHeader.substring(7);
        // Subject у токені — це username, його і повертаємо
        return jwtService.extractSubject(token);
    }
}