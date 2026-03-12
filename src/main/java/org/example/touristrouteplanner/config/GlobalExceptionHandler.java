package org.example.touristrouteplanner.config;

import org.example.touristrouteplanner.dtos.ErrorDto;
import org.example.touristrouteplanner.exceptions.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

/**
 * Глобальний обробник винятків для всіх контролерів (ControllerAdvice).
 * Ідея проста: коли десь у коді кидається певний Exception — ми повертаємо
 * зрозумілий HTTP статус + повідомлення/DTO.
 *
 * ВАЖЛИВО: логіку не змінював — лише додав українські коментарі.
 */
@ControllerAdvice
public class GlobalExceptionHandler {


    // Обробляємо UserAlreadyExistsException.class і повертаємо відповідний HTTP статус
    // 409 CONFLICT — коли намагаємось зареєструвати користувача, який вже існує
    @ExceptionHandler(UserAlreadyExistsException.class)
    public ResponseEntity<String> handleUserAlreadyExists(UserAlreadyExistsException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ex.getMessage());
    }


    // Обробляємо AuthenticationFailedException.class і повертаємо відповідний HTTP статус
    // 401 UNAUTHORIZED — коли логін/токен некоректні
    @ExceptionHandler(AuthenticationFailedException.class)
    public ResponseEntity<String> handleAuthenticationFailed(AuthenticationFailedException ex) {
        return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body(ex.getMessage());
    }


    // Обробляємо IllegalAddressException.class і повертаємо відповідний HTTP статус
    // 400 BAD_REQUEST — неправильна адреса або немає результатів геокодування
    @ExceptionHandler(IllegalAddressException.class)
    public ResponseEntity<String> handleIllegalAddress(IllegalAddressException ex) {
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ex.getMessage());
    }


    // Обробляємо PathNotFoundException.class і повертаємо відповідний HTTP статус
    // 404 NOT_FOUND — шлях/маршрут не знайдено
    @ExceptionHandler(PathNotFoundException.class)
    public ResponseEntity<String> handlePathNotFound(PathNotFoundException ex) {
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(ex.getMessage());
    }


    // Обробляємо UserNotFoundException.class і повертаємо відповідний HTTP статус
    // 404 NOT_FOUND — користувача не знайдено
    @ExceptionHandler(UserNotFoundException.class)
    public ResponseEntity<String> handleUserNotFound(UserNotFoundException ex) {
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(ex.getMessage());
    }


    // Обробляємо LocationNotFoundException.class і повертаємо відповідний HTTP статус
    // 404 NOT_FOUND — локацію не знайдено
    @ExceptionHandler(LocationNotFoundException.class)
    public ResponseEntity<String> handleLocationNotFound(LocationNotFoundException ex) {
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(ex.getMessage());
    }


    // Обробляємо UnauthorizedAccessException.class і повертаємо відповідний HTTP статус
    // 403 FORBIDDEN — користувач не має доступу до ресурсу
    @ExceptionHandler(UnauthorizedAccessException.class)
    public ResponseEntity<String> handleUnauthorizedAccess(UnauthorizedAccessException ex) {
        return ResponseEntity
                .status(HttpStatus.FORBIDDEN)
                .body(ex.getMessage());
    }


    // Обробляємо DuplicatePathNameException.class і повертаємо відповідний HTTP статус
    // 409 CONFLICT — конфлікт імені маршруту (наприклад, дубль)
    @ExceptionHandler(DuplicatePathNameException.class)
    public ResponseEntity<String> handleDuplicatePathName(DuplicatePathNameException ex) {
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(ex.getMessage());
    }


    // Обробляємо InsufficientLocationsException.class і повертаємо відповідний HTTP статус
    // 400 BAD_REQUEST — недостатньо локацій для виконання операції (наприклад оптимізації)
    @ExceptionHandler(InsufficientLocationsException.class)
    public ResponseEntity<String> handleInsufficientLocations(InsufficientLocationsException ex) {
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ex.getMessage());
    }


    // Обробляємо MethodArgumentNotValidException.class і повертаємо відповідний HTTP статус
    // 400 BAD_REQUEST — помилки валідації @Valid (інформація по полях повернеться у ErrorDto)
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorDto> handleValidation(MethodArgumentNotValidException ex) {
        // 1) Створюємо DTO, який буде містити мапу field -> message
        ErrorDto errorDto = new ErrorDto();
        // 2) Проходимось по всіх помилках валідації і записуємо їх у мапу
        ex.getBindingResult().getFieldErrors()
                .forEach(err -> errorDto.getErrors().put(err.getField(), err.getDefaultMessage()));
        // 3) Повертаємо 400 і тіло з усіма помилками
        return ResponseEntity.badRequest().body(errorDto);
    }


    // Обробляємо RuntimeException.class і повертаємо відповідний HTTP статус
    // 500 INTERNAL_SERVER_ERROR — fallback для непередбачених RuntimeException (з текстом помилки)
    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<String> handleRuntimeException(RuntimeException ex) {
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body("An unexpected error occurred: " + ex.getMessage());
    }


    // Обробляємо Exception.class і повертаємо відповідний HTTP статус
    // 500 INTERNAL_SERVER_ERROR — fallback для будь-яких інших Exception (без деталей)
    @ExceptionHandler(Exception.class)
    public ResponseEntity<String> handleException(Exception ex) {
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body("An unexpected error occurred");
    }
}