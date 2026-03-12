package org.example.touristrouteplanner.controllers;

import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.example.touristrouteplanner.dtos.records.RegisterLocationDto;
import org.example.touristrouteplanner.dtos.records.PathResponseDto;
import org.example.touristrouteplanner.dtos.records.ShowLocationSetDto;
import org.example.touristrouteplanner.dtos.CreatePathDto;

import java.util.List;
import org.example.touristrouteplanner.exceptions.AuthenticationFailedException;
import org.example.touristrouteplanner.security.JwtService;
import org.example.touristrouteplanner.services.PathsService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;

/**
 * Контролер для роботи з маршрутами (paths): створення, видалення, додавання/видалення локацій, оптимізація.
 * В усіх методах ми беремо username з Authorization: Bearer <token>, щоб працювати з даними конкретного користувача.
 *
 * ВАЖЛИВО: логіку не змінював — лише додав українські коментарі.
 */
@AllArgsConstructor
@RestController
@RequestMapping("/paths")
public class PathsController {
    // Сервіс бізнес-логіки для маршрутів (створення/оновлення/оптимізація)
    private final PathsService pathsService;
    // JWT-сервіс: витягуємо username із access token
    private final JwtService jwtService;


    // Створюємо новий маршрут для поточного користувача
    @PostMapping
    public ResponseEntity<ShowLocationSetDto> createPath(
            @Valid @RequestBody CreatePathDto createPathDto,
            @RequestHeader("Authorization") String authHeader
    ) {
        // 1) Дістаємо username з JWT, щоб працювати в контексті поточного користувача
        String username = extractUsernameFromAuthHeader(authHeader);

        // 2) Викликаємо сервіс: створюємо маршрут і отримуємо DTO створеного маршруту
        ShowLocationSetDto createdPath = pathsService.createPath(
                createPathDto,
                username
        );

        // 3) Формуємо Location URI на новостворений ресурс (/paths/{id})
        URI uri = UriComponentsBuilder.fromPath("/paths/{id}")
                .buildAndExpand(createdPath.id())
                .toUri();

        // 4) Повертаємо 201 Created + тіло відповіді
        return ResponseEntity.created(uri).body(createdPath);
    }


    // Видаляємо маршрут за id (тільки якщо він належить поточному користувачу)
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePath(
            @PathVariable Integer id,
            @RequestHeader("Authorization") String authHeader
    ) {
        // 1) Дістаємо username з JWT, щоб працювати в контексті поточного користувача
        String username = extractUsernameFromAuthHeader(authHeader);

        // 2) Сервіс виконує перевірку доступу і видаляє маршрут
        pathsService.deletePath(id, username);

        // 3) 204 No Content — успішно видалено, без тіла
        return ResponseEntity.noContent().build();
    }


    // Додаємо локацію в маршрут
    @PostMapping("/{id}/locations")
    public ResponseEntity<ShowLocationSetDto> addLocationToPath(
            @PathVariable Integer id,
            @RequestHeader("Authorization") String authHeader,
            @Valid @RequestBody RegisterLocationDto registerLocationDto
    ) {
        // 1) Дістаємо username з JWT, щоб працювати в контексті поточного користувача
        String username = extractUsernameFromAuthHeader(authHeader);

        // 2) Сервіс додає локацію в маршрут і повертає оновлений набір локацій
        var updatedLocationSet = pathsService.addLocationToPath(
                id,
                registerLocationDto,
                username
        );

        return ResponseEntity.ok(updatedLocationSet);
    }


    // Видаляємо локацію (locationId) з маршруту (id)
    @DeleteMapping("/{id}/locations/{locationId}")
    public ResponseEntity<ShowLocationSetDto> deleteLocationFromPath(
            @PathVariable Integer id,
            @PathVariable Integer locationId,
            @RequestHeader("Authorization") String authHeader
    ) {
        // 1) Дістаємо username з JWT, щоб працювати в контексті поточного користувача
        String username = extractUsernameFromAuthHeader(authHeader);

        // 2) Сервіс видаляє локацію з маршруту і повертає оновлений DTO
        ShowLocationSetDto updatedLocationSet = pathsService.deleteLocationFromPath(
                id,
                locationId,
                username
        );

        return ResponseEntity.ok(updatedLocationSet);
    }


    // Оптимізуємо маршрут (наприклад, перерахунок порядку проходження точок)
    @PostMapping("/{id}/optimize")
    public ResponseEntity<PathResponseDto> optimizePath(
            @PathVariable Integer id,
            @RequestHeader("Authorization") String authHeader
    ) {
        // 1) Дістаємо username з JWT, щоб працювати в контексті поточного користувача
        String username = extractUsernameFromAuthHeader(authHeader);

        // 2) Сервіс виконує оптимізацію і повертає оптимізований маршрут
        var optimizedPath = pathsService.optimizePath(id, username);

        return ResponseEntity.ok(optimizedPath);
    }


    // Отримуємо всі маршрути поточного користувача
    @GetMapping
    public ResponseEntity<List<PathResponseDto>> getAllPaths(
            @RequestHeader("Authorization") String authHeader
    ) {
        // 1) Дістаємо username з JWT, щоб працювати в контексті поточного користувача
        String username = extractUsernameFromAuthHeader(authHeader);

        // 2) Сервіс читає всі маршрути користувача і повертає список DTO
        var routes = pathsService.getAllPaths(username);

        return ResponseEntity.ok(routes);
    }


    // Отримуємо всі локації для конкретного маршруту (id)
    @GetMapping("/{id}")
    public ResponseEntity<ShowLocationSetDto> getLocationsInPath(
            @PathVariable Integer id,
            @RequestHeader("Authorization") String authHeader
    ) {
        // 1) Дістаємо username з JWT, щоб працювати в контексті поточного користувача
        String username = extractUsernameFromAuthHeader(authHeader);

        // 2) Сервіс повертає набір локацій для маршруту з перевіркою доступу
        var locationSet = pathsService.getLocationSet(id, username);

        return ResponseEntity.ok(locationSet);
    }


    // Допоміжний метод: перевіряємо Bearer-токен і дістаємо з нього username
    private String extractUsernameFromAuthHeader(String authHeader) {
        // Якщо формат не "Bearer <token>" — вважаємо токен/заголовок некоректним
        if (!authHeader.startsWith("Bearer ")) {
            throw new AuthenticationFailedException("Invalid access token");
        }
        // Відрізаємо "Bearer " і отримуємо сам JWT
        String token = authHeader.substring(7);
        // У subject зберігається username — повертаємо його
        return jwtService.extractSubject(token);
    }
}