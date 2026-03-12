package org.example.touristrouteplanner.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.MacAlgorithm;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.security.Key;
import java.util.Date;

/**
 * Сервіс для роботи з JWT-токенами:
 *  - генерація access token,
 *  - читання (парсинг) claims,
 *  - перевірка валідності та терміну дії.
 *
 * Використовується бібліотека JJWT (io.jsonwebtoken.*).
 * ВАЖЛИВО: логіка не змінювалась — лише додані коментарі.
 */
@Component
public class JwtService {

    // Секрет у Base64 (береться з application.properties/yml)
    @Value("${spring.jwt.secret}")
    private String secretBase64;

    // Тривалість життя access token у хвилинах (за замовчуванням 15)
    @Value("${spring.jwt.accessTokenExpiration:15}")
    private long accessExpMinutes;

    // choose HS256; if your secret is 64 bytes you can switch to HS512
    // Обраний алгоритм підпису токена (HMAC SHA-256)
    private static final MacAlgorithm ALG = Jwts.SIG.HS256;

    /**
     * Перетворюємо Base64-секрет у ключ для HMAC підпису/перевірки.
     */
    private Key key() {
        // 1) Декодуємо secret з Base64 в байти
        byte[] keyBytes = Decoders.BASE64.decode(secretBase64);

        // 2) Створюємо HMAC-ключ із цих байтів
        return Keys.hmacShaKeyFor(keyBytes);
    }

    /**
     * Генеруємо JWT для конкретного користувача (subject = username).
     */
    public String generate(String subjectUsername) {
        // 1) Поточний час (milliseconds since epoch)
        long now = System.currentTimeMillis();

        // 2) Будуємо токен: subject, issuedAt, expiration + підпис
        return Jwts.builder()
                .subject(subjectUsername)
                .issuedAt(new Date(now))
                .expiration(new Date(now + accessExpMinutes * 60_000))
                .signWith(key())
                .compact();
    }

    /**
     * Дістаємо subject (username) із токена.
     * (Параметр тут названий username, але фактично це token — логіку не чіпаємо.)
     */
    public String extractSubject(String username) {
        // 1) Парсимо claims
        Claims c = extractAllClaims(username);

        // 2) Повертаємо subject
        return c.getSubject();
    }

    /**
     * Перевіряємо:
     *  - що subject у токені збігається з очікуваним,
     *  - що токен ще не протермінований.
     */
    public boolean isValid(String token, String expectedSubject) {
        // 1) Парсимо claims з токена
        Claims c = extractAllClaims(token);

        // 2) Перевіряємо subject + дату expiration
        return expectedSubject.equalsIgnoreCase(c.getSubject())
                && c.getExpiration().after(new Date());
    }

    /**
     * Низькорівневий метод: парсить токен і повертає всі claims.
     */
    private Claims extractAllClaims(String token) {
        return Jwts.parser()
                // 1) Вказуємо ключ для перевірки підпису
                .verifyWith((SecretKey) key())
                // 2) Будуємо parser і парсимо підписаний токен
                .build()
                .parseSignedClaims(token)
                // 3) Дістаємо payload (claims)
                .getPayload();
    }
}
