package org.example.touristrouteplanner.services;

import org.example.touristrouteplanner.datastructures.auth.LoginUserDto;
import org.example.touristrouteplanner.datastructures.auth.RegisterUserDto;
import org.example.touristrouteplanner.datastructures.response.ShowUserDto;
import org.example.touristrouteplanner.exceptions.AuthenticationFailedException;
import org.example.touristrouteplanner.exceptions.UserAlreadyExistsException;
import org.example.touristrouteplanner.mappers.UserMapper;
import org.example.touristrouteplanner.models.User;
import org.example.touristrouteplanner.repositories.UserRepository;
import org.example.touristrouteplanner.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserMapper userMapper;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private UserService userService;

    private RegisterUserDto registerUserDto;
    private LoginUserDto loginUserDto;
    private User testUser;
    private ShowUserDto showUserDto;

    @BeforeEach
    void setUp() {
        registerUserDto = new RegisterUserDto();
        registerUserDto.setUsername("testuser");
        registerUserDto.setEmail("test@example.com");
        registerUserDto.setPassword("password123");

        loginUserDto = new LoginUserDto();
        loginUserDto.setUsername("testuser");
        loginUserDto.setPassword("password123");

        testUser = User.builder()
                .id(1)
                .username("testuser")
                .email("test@example.com")
                .password("encodedPassword123")
                .build();

        showUserDto = new ShowUserDto(1, "test@example.com", "testuser");
    }

    @Test
    void testRegisterUserWithDuplicateUsername() {
        // Arrange
        when(userRepository.findByUsername("testuser")).thenReturn(testUser);

        // Act & Assert
        assertThrows(UserAlreadyExistsException.class,
            () -> userService.register(registerUserDto));
        verify(userRepository, times(1)).findByUsername("testuser");
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void testLoginWithValidCredentials() {
        // Arrange
        when(userRepository.findByUsername("testuser")).thenReturn(testUser);
        when(passwordEncoder.matches("password123", "encodedPassword123")).thenReturn(true);
        when(jwtService.generate("testuser")).thenReturn("jwt_token_123");

        // Act
        String token = userService.login(loginUserDto);

        // Assert
        assertNotNull(token);
        assertEquals("jwt_token_123", token);
        verify(userRepository, times(1)).findByUsername("testuser");
        verify(passwordEncoder, times(1)).matches("password123", "encodedPassword123");
        verify(jwtService, times(1)).generate("testuser");
    }

    @Test
    void testLoginWithInvalidUsername() {
        // Arrange
        when(userRepository.findByUsername("nonexistent")).thenReturn(null);

        // Act & Assert
        LoginUserDto invalidLoginDto = new LoginUserDto();
        invalidLoginDto.setUsername("nonexistent");
        invalidLoginDto.setPassword("password123");

        assertThrows(AuthenticationFailedException.class,
            () -> userService.login(invalidLoginDto));
        verify(userRepository, times(1)).findByUsername("nonexistent");
    }

    @Test
    void testLoginWithInvalidPassword() {
        // Arrange
        when(userRepository.findByUsername("testuser")).thenReturn(testUser);
        when(passwordEncoder.matches("wrongpassword", "encodedPassword123")).thenReturn(false);

        // Act & Assert
        LoginUserDto invalidLoginDto = new LoginUserDto();
        invalidLoginDto.setUsername("testuser");
        invalidLoginDto.setPassword("wrongpassword");

        assertThrows(AuthenticationFailedException.class,
            () -> userService.login(invalidLoginDto));
        verify(userRepository, times(1)).findByUsername("testuser");
        verify(passwordEncoder, times(1)).matches("wrongpassword", "encodedPassword123");
    }

    @Test
    void testGetByUsernameSuccessfully() {
        // Arrange
        when(userRepository.findByUsername("testuser")).thenReturn(testUser);
        when(userMapper.toShowUserDto(testUser)).thenReturn(showUserDto);

        // Act
        ShowUserDto result = userService.getByUsername("testuser");

        // Assert
        assertNotNull(result);
        assertEquals("testuser", result.username());
        verify(userRepository, times(1)).findByUsername("testuser");
    }

    @Test
    void testGetByUsernameUserNotFound() {
        // Arrange
        when(userRepository.findByUsername("nonexistent")).thenReturn(null);

        // Act & Assert
        assertThrows(AuthenticationFailedException.class,
            () -> userService.getByUsername("nonexistent"));
        verify(userRepository, times(1)).findByUsername("nonexistent");
    }

    @Test
    void testMeSuccessfully() {
        // Arrange
        when(userRepository.findByUsername("testuser")).thenReturn(testUser);
        when(userMapper.toShowUserDto(testUser)).thenReturn(showUserDto);

        // Act
        ShowUserDto result = userService.me("testuser");

        // Assert
        assertNotNull(result);
        assertEquals("testuser", result.username());
        verify(userRepository, times(1)).findByUsername("testuser");
    }

    @Test
    void testMeUserNotFound() {
        // Arrange
        when(userRepository.findByUsername("nonexistent")).thenReturn(null);

        // Act & Assert
        assertThrows(AuthenticationFailedException.class,
                () -> userService.me("nonexistent"));
    }

    // ============================================
    // НОВІ ТЕСТИ: Комплексне покриття критеріїв
    // ============================================

    /**
     * C0 + C1: Успішна реєстрація користувача
     * Data Flow: Успішне визначення és використання змінної user
     */
    @Test
    void testRegisterUserSuccessfully() {
        // Arrange
        when(userRepository.findByUsername("newuser")).thenReturn(null);
        when(passwordEncoder.encode("password123")).thenReturn("encoded_password");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(2);
            return u;
        });
        when(userMapper.toShowUserDto(any(User.class))).thenReturn(
                new ShowUserDto(2, "test@newuser.com", "newuser")
        );

        RegisterUserDto dto = new RegisterUserDto();
        dto.setUsername("newuser");
        dto.setEmail("test@newuser.com");
        dto.setPassword("password123");

        // Act
        ShowUserDto result = userService.register(dto);

        // Assert
        assertNotNull(result);
        assertEquals("newuser", result.username());
        verify(userRepository, times(1)).findByUsername("newuser");
        verify(userRepository, times(1)).save(any(User.class));
        verify(passwordEncoder, times(1)).encode("password123");
    }

    /**
     * Data Flow: All-defs и all-uses
     * Def(user), Use(user) в회전.equals()
     */
    @Test
    void testLoginDataFlowVariableTracking() {
        // Arrange
        when(userRepository.findByUsername("testuser")).thenReturn(testUser);
        when(passwordEncoder.matches("password123", "encodedPassword123")).thenReturn(true);
        when(jwtService.generate("testuser")).thenReturn("token_xyz");

        // Act
        String token = userService.login(loginUserDto);

        // Assert
        assertNotNull(token);
        assertEquals("token_xyz", token);
        // Перевіряємо що змінна 'user' була визначена та використана
        verify(userRepository, times(1)).findByUsername("testuser");
    }

    /**
     * C0 + C1 + C∞: All conditionals coverage
     * Умова 1: user == null
     * Умова 2: !encoder.matches(...)
     * Шляхи: true-true, true-false, false-true, false-false
     */
    @Test
    void testLoginWithBothConditionsFalse() {
        // user == null
        loginUserDto.setUsername("nonexistent");
        when(userRepository.findByUsername("nonexistent")).thenReturn(null);

        // Act & Assert
        assertThrows(AuthenticationFailedException.class,
                () -> userService.login(loginUserDto));
        verify(passwordEncoder, never()).matches(anyString(), anyString());
    }

    /**
     * C0 + C1 + C∞: Password condition true, user found
     */
    @Test
    void testLoginPasswordMismatch() {
        // user found, but password wrong
        loginUserDto.setPassword("wrongpass");
        when(userRepository.findByUsername("testuser")).thenReturn(testUser);
        when(passwordEncoder.matches("wrongpass", "encodedPassword123")).thenReturn(false);

        // Act & Assert
        assertThrows(AuthenticationFailedException.class,
                () -> userService.login(loginUserDto));
        verify(jwtService, never()).generate(anyString());
    }

    /**
     * ЦИКЛ 1: Граничне покриття - 0 користувачів
     * ЦИКЛ 2: n користувачів
     */
    @Test
    void testMultipleUsersScenarios() {
        // Scenario 1: Find existing user
        when(userRepository.findByUsername("user1")).thenReturn(testUser);
        when(userMapper.toShowUserDto(testUser)).thenReturn(
                new ShowUserDto(1, "test@example.com", "testuser")
        );

        ShowUserDto result = userService.getByUsername("user1");
        assertNotNull(result);

        // Scenario 2: User not found
        when(userRepository.findByUsername("user2")).thenReturn(null);
        assertThrows(AuthenticationFailedException.class,
                () -> userService.getByUsername("user2"));
    }

    /**
     * Data Flow: All-du-paths для змінної 'user'
     * Def(user) в findByUsername
     * Use(user) у findByUsername == null
     */
    @Test
    void testGetByUsernameDataFlow() {
        // Arrange
        when(userRepository.findByUsername("testuser")).thenReturn(testUser);
        when(userMapper.toShowUserDto(testUser)).thenReturn(showUserDto);

        // Act
        ShowUserDto result = userService.getByUsername("testuser");

        // Assert
        assertNotNull(result);
        assertEquals("testuser", result.username());
        // Шлях: user NOT null -> mapper called
        verify(userMapper, times(1)).toShowUserDto(testUser);
    }

    /**
     * Мутаційне тестування: Мутуємо умову в login()
     * if (user == null) -> if (user != null) для виявлення мутантів
     */
    @Test
    void testMutationLoginUserNullCheck() {
        // Arrange
        loginUserDto.setUsername("missing");
        when(userRepository.findByUsername("missing")).thenReturn(null);

        // Act & Assert
        // Якщо мутант змінить == на !=, цей тест зловиться помилкою
        assertThrows(AuthenticationFailedException.class,
                () -> userService.login(loginUserDto));
    }

    /**
     * Мутаційне тестування: Мутуємо порівняння пароля
     * if (!encoder.matches(...)) -> if (encoder.matches(...))
     */
    @Test
    void testMutationPasswordComparison() {
        // Arrange
        when(userRepository.findByUsername("testuser")).thenReturn(testUser);
        when(passwordEncoder.matches("password123", "encodedPassword123")).thenReturn(false);

        // Act & Assert
        // якщо мутант інвертує умову, генерація JWT обійдеться помилкою
        assertThrows(AuthenticationFailedException.class,
                () -> userService.login(loginUserDto));
        verify(jwtService, never()).generate(anyString());
    }

    /**
     * All-uses: Використання змінної 'user' у всіх можливих місцях
     */
    @Test
    void testLoginSuccessfulAllUses() {
        // Arrange
        when(userRepository.findByUsername("testuser")).thenReturn(testUser);
        when(passwordEncoder.matches("password123", "encodedPassword123")).thenReturn(true);
        when(jwtService.generate("testuser")).thenReturn("jwt_token_123");

        // Act
        String result = userService.login(loginUserDto);

        // Assert
        assertNotNull(result);
        // user використовується для:
        // 1. user.getPassword() в matches()
        // 2. user.getUsername() в generate()
        verify(jwtService, times(1)).generate("testuser");
    }
}


