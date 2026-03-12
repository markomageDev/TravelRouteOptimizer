package org.example.touristrouteplanner.security;

import lombok.RequiredArgsConstructor;
import org.example.touristrouteplanner.models.User;
import org.example.touristrouteplanner.repositories.UserRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Сервіс, який "пояснює" Spring Security, як саме знаходити користувача за username.
 * Тут ми беремо користувача з БД і перетворюємо його у формат UserDetails.
 *
 * ВАЖЛИВО: логіка не змінювалась — лише додані коментарі.
 */
@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {
    // Репозиторій для доступу до користувачів у БД
    private final UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        // 1) Шукаємо користувача в БД по username
        User u = userRepository.findByUsername(username);

        // 2) Якщо користувача нема — кидаємо стандартну помилку для Spring Security
        if (u == null) {
            throw new UsernameNotFoundException("user not found");
        }

        // 3) Повертаємо UserDetails, який Spring Security буде використовувати для аутентифікації/авторизації
        return new org.springframework.security.core.userdetails.User(
                u.getUsername(), u.getPassword(), List.of(new SimpleGrantedAuthority("ROLE_USER"))
        );
    }
}