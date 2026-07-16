package org.example.touristrouteplanner.services;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.example.touristrouteplanner.datastructures.auth.LoginUserDto;
import org.example.touristrouteplanner.datastructures.auth.RegisterUserDto;
import org.example.touristrouteplanner.datastructures.response.ShowUserDto;
import org.example.touristrouteplanner.exceptions.AuthenticationFailedException;
import org.example.touristrouteplanner.exceptions.UserAlreadyExistsException;
import org.example.touristrouteplanner.mappers.UserMapper;
import org.example.touristrouteplanner.models.User;
import org.example.touristrouteplanner.repositories.UserRepository;
import org.example.touristrouteplanner.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@RequiredArgsConstructor
@Service
public class UserService {
    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder encoder;
    private final JwtService jwtService;

    @Transactional
    public ShowUserDto register(RegisterUserDto dto) {
        String username = dto.username();
        String email = dto.email();

        if (userRepository.findByUsername(username) != null) {
            throw new UserAlreadyExistsException("Username already in use");
        }

        if (userRepository.findByEmail(email) != null) {
            throw new UserAlreadyExistsException("Email already in use");
        }

        var user = userRepository.save(
                new User(email, username, encoder.encode(dto.password()))
        );

        return userMapper.toShowUserDto(user);
    }

    public String login(LoginUserDto loginUserDto) {
        User user = userRepository.findByUsername(loginUserDto.username());
        if (user == null) {
            throw new AuthenticationFailedException("Unknown username");
        }

        if (!encoder.matches(loginUserDto.password(), user.getPassword())) {
            throw new AuthenticationFailedException("Invalid password");
        }

        return jwtService.generate(user.getUsername());
    }

    public ShowUserDto getByUsername(String username) {
        return me(username);
    }

    public ShowUserDto me(String username) {
        User user = userRepository.findByUsername(username);
        if (user == null) {
            throw new AuthenticationFailedException("user not found");
        }

        return userMapper.toShowUserDto(user);
    }
}