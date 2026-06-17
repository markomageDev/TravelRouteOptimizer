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

@RequiredArgsConstructor
@Service
public class UserService {
    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder encoder;
    private final JwtService jwtService;

    @Transactional
    public ShowUserDto register(RegisterUserDto dto) {
        String username = dto.getUsername();

        if (userRepository.findByUsername(username) != null) {
            throw new UserAlreadyExistsException("username already in use");
        }

        User user = User.builder()
                .email(dto.getEmail())
                .username(username)
                .password(encoder.encode(dto.getPassword()))
                .build();

        userRepository.save(user);
        return userMapper.toShowUserDto(user);
    }

    public String login(LoginUserDto loginUserDto) {
        User user = userRepository.findByUsername(loginUserDto.getUsername());
        if (user == null) {
            throw new AuthenticationFailedException("Unknown username");
        }

        if (!encoder.matches(loginUserDto.getPassword(), user.getPassword())) {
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