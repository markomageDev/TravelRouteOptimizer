package org.example.touristrouteplanner.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

import java.util.List;

/**
 * CORS-конфігурація для бекенду.
 * CORS потрібен, щоб браузер дозволяв фронтенду (інший домен/порт) викликати наш API.
 * Тут ми реєструємо CorsFilter, який буде додавати потрібні заголовки у відповіді.
 *
 * ВАЖЛИВО: логіку не змінював — лише додав українські коментарі.
 */
@Configuration
public class CorsConfig {


    // Регіструємо Spring Bean з CorsFilter, який застосовується до всіх запитів
    @Bean
    public CorsFilter corsFilter() {
        // 1) Джерело, яке дозволяє привʼязати CORS-налаштування до конкретних URL-патернів
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        // 2) Обʼєкт конфігурації CORS: тут описуємо що саме дозволено
        CorsConfiguration config = new CorsConfiguration();

        // 3) Дозволяємо передавати credentials (наприклад cookies/authorization) у CORS-запитах
        config.setAllowCredentials(true);
        // allow exact dev origin(s) and also pattern for 127.0.0.1
        // 4) Явно дозволяємо конкретні origins (типово для dev-фронтенду)
        config.setAllowedOrigins(List.of("http://localhost:5173", "http://localhost:3000"));
        // 5) Дозволяємо шаблони origin (зручно для різних портів localhost/127.0.0.1)
        config.setAllowedOriginPatterns(List.of("http://localhost:*", "http://127.0.0.1:*"));
        // 6) Дозволяємо будь-які заголовки, які може надіслати фронтенд
        config.addAllowedHeader("*");
        // 7) Дозволяємо будь-які HTTP-методи (GET/POST/PUT/DELETE/...)
        config.addAllowedMethod("*");
        // expose Authorization so browser clients can read it if needed
        // 8) Відкриваємо зазначені заголовки для читання з браузера (інакше JS їх не побачить)
        config.setExposedHeaders(List.of("Authorization"));

        // 9) Реєструємо цю CORS-конфігурацію для всіх шляхів "/*" (тобто для всього API)
        source.registerCorsConfiguration("/**", config);
        // 10) Повертаємо CorsFilter, який буде застосовувати ці правила
        return new CorsFilter(source);
    }
}