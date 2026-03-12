package org.example.touristrouteplanner.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Arrays;

/**
 * Фільтр, який запускається один раз на кожен HTTP-запит (OncePerRequestFilter).
 * Його задача:
 *  - витягнути JWT (з cookie або з заголовка Authorization),
 *  - валідувати його,
 *  - якщо все ок — встановити Authentication у SecurityContext.
 *
 * ВАЖЛИВО: логіка не змінювалась — лише додані коментарі.
 */
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    // Сервіс для роботи з JWT: діставати subject, перевіряти валідність, тощо
    private final JwtService jwt;

    // Сервіс, який завантажує користувача (UserDetails) за username
    private final UserDetailsService uds;

    /**
     * Дістаємо токен із запиту:
     *  - спочатку з cookie "access_token"
     *  - потім (як fallback) з заголовка Authorization: Bearer <token>
     */
    private String resolveToken(HttpServletRequest req) {
        // 1) Якщо cookies є — пробуємо знайти потрібну cookie
        if (req.getCookies() != null) {
            Cookie c = Arrays.stream(req.getCookies())
                    .filter(x -> "access_token".equals(x.getName()))
                    .findFirst().orElse(null);

            // 2) Перевіряємо, що cookie не пуста, і токен в ній не blank
            if (c != null && c.getValue() != null && !c.getValue().isBlank()) {
                return c.getValue();
            }
        }

        // 3) Якщо в cookie нема — пробуємо заголовок Authorization
        String h = req.getHeader("Authorization");
        if (h != null && h.startsWith("Bearer ")) return h.substring(7);

        // 4) Якщо токен не знайдений — повертаємо null
        return null;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {

        // Не перезаписуємо Authentication, якщо він already встановлений
        if (SecurityContextHolder.getContext().getAuthentication() == null) {
            // 1) Витягуємо токен із запиту
            String token = resolveToken(req);

            if (token != null) {
                try {
                    // 2) Дістаємо username (subject) з токена
                    String username = jwt.extractSubject(token);

                    // 3) Завантажуємо користувача з БД/сервісу
                    UserDetails ud = uds.loadUserByUsername(username);

                    // 4) Перевіряємо токен (subject + expiration)
                    if (jwt.isValid(token, ud.getUsername())) {
                        // 5) Формуємо Authentication для Spring Security
                        var auth = new UsernamePasswordAuthenticationToken(ud, null, ud.getAuthorities());

                        // 6) Записуємо Authentication у контекст безпеки
                        SecurityContextHolder.getContext().setAuthentication(auth);
                    }
                } catch (Exception ignored) {} // Якщо токен некоректний/протермінований — не встановлюємо Authentication
            }
        }

        // Передаємо запит далі по ланцюжку фільтрів
        chain.doFilter(req, res);
    }
}
