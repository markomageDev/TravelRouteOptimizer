package org.example.touristrouteplanner.security;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.http.HttpMethod;

/**
 * Основна конфігурація Spring Security для API:
 *  - вимикаємо CSRF (бо у нас stateless API),
 *  - робимо сесії STATELESS (аутентифікація тільки через JWT),
 *  - налаштовуємо доступ до ендпоінтів,
 *  - підключаємо JwtAuthenticationFilter до ланцюжка фільтрів.
 *
 * ВАЖЛИВО: логіка не змінювалась — лише додані коментарі.
 */
@Configuration
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    // Наш фільтр, який дістає JWT із запиту і виставляє Authentication
    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                // 1) CSRF для stateless API зазвичай вимикають (особливо якщо нема cookie-сесій)
                .csrf(csrf -> csrf.disable())

                // 2) Забороняємо створення/використання HTTP-сесій — кожен запит самодостатній
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                // 3) Налаштовуємо правила доступу
                .authorizeHttpRequests(auth -> auth
                        // Дозволяємо OPTIONS на все — потрібно для CORS preflight-запитів з браузера
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll() // allow CORS preflight

                        // Публічні ендпоінти для реєстрації та логіну
                        .requestMatchers("/auth/register", "/auth/login").permitAll()

                        // Все інше — тільки для залогінених користувачів
                        .anyRequest().authenticated()
                )

                // 4) Додаємо JWT-фільтр ДО стандартного UsernamePasswordAuthenticationFilter,
                //    щоб SecurityContext встиг заповнитись перед перевіркою доступу
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        // 5) Повертаємо зібраний SecurityFilterChain
        return http.build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        // BCrypt — стандартний безпечний енкодер для паролів (хешування)
        return new BCryptPasswordEncoder();
    }

    @Bean
    AuthenticationManager authenticationManager(AuthenticationConfiguration cfg) throws Exception {
        // Беремо AuthenticationManager, який Spring збирає автоматично з наших налаштувань
        return cfg.getAuthenticationManager();
    }
}
