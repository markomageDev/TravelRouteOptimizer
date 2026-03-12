package org.example.touristrouteplanner.services;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.example.touristrouteplanner.dtos.LoginUserDto;
import org.example.touristrouteplanner.dtos.RegisterUserDto;
import org.example.touristrouteplanner.dtos.records.ShowUserDto;
import org.example.touristrouteplanner.exceptions.AuthenticationFailedException;
import org.example.touristrouteplanner.exceptions.UserAlreadyExistsException;
import org.example.touristrouteplanner.mappers.UserMapper;
import org.example.touristrouteplanner.models.User;
import org.example.touristrouteplanner.repositories.UserRepository;
import org.example.touristrouteplanner.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * Сервіс аутентифікації та реєстрації користувачів.
 * Коментарі українською — короткі підказки про поведінку методів.
 * Код бізнес-логіки не змінювався.
 */
@RequiredArgsConstructor
@Service
public class UserService {
    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder encoder;
    private final JwtService jwtService;

    @Transactional
    public ShowUserDto register(RegisterUserDto dto) {
        // Витягуємо ім'я користувача з DTO
        String username = dto.getUsername();

        // Перевірка наявності такого імені користувача
        if (userRepository.findByUsername(username) != null) {
            throw new UserAlreadyExistsException("username already in use");
        }

        // Створюємо сутність User та хешуємо пароль
        User user = User.builder()
                .email(dto.getEmail())
                .username(username)
                .password(encoder.encode(dto.getPassword()))
                .build();

        // Зберігаємо нового користувача
        userRepository.save(user);
        return userMapper.toShowUserDto(user);
    }

    public String login(LoginUserDto loginUserDto) {
        // Завантажуємо користувача за username для перевірки пароля
        User user = userRepository.findByUsername(loginUserDto.getUsername());
        if (user == null) {
            throw new AuthenticationFailedException("Unknown username");
        }

        if (!encoder.matches(loginUserDto.getPassword(), user.getPassword())) {
            throw new AuthenticationFailedException("Invalid password");
        }

        // Генеруємо JWT для автентифікованого користувача
        return jwtService.generate(user.getUsername());
    }

    public ShowUserDto getByUsername(String username) {
        return me(username);
    }

    public ShowUserDto me(String username) {
        // Завантажуємо користувача і повертаємо DTO
        User user = userRepository.findByUsername(username);
        if (user == null) {
            throw new AuthenticationFailedException("user not found");
        }

        return userMapper.toShowUserDto(user);
    }
}