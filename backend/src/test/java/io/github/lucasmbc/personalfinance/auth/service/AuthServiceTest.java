package io.github.lucasmbc.personalfinance.auth.service;

import io.github.lucasmbc.personalfinance.auth.dto.response.AuthTokensResponse;
import io.github.lucasmbc.personalfinance.common.exception.BusinessException;
import io.github.lucasmbc.personalfinance.refreshtoken.service.RefreshTokenService;
import io.github.lucasmbc.personalfinance.security.jwt.JwtService;
import io.github.lucasmbc.personalfinance.user.entity.User;
import io.github.lucasmbc.personalfinance.user.repository.UserRepository;
import io.github.lucasmbc.personalfinance.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final String NAME = "John Doe";
    private static final String EMAIL = "john@example.com";
    private static final String PASSWORD = "password123";
    private static final String ENCODED_PASSWORD = "$2a$10$encodedPassword";
    private static final String ACCESS_TOKEN = "access-token";
    private static final String REFRESH_TOKEN = "refresh-token";

    @Mock
    private UserService userService;

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private RefreshTokenService refreshTokenService;

    @Mock
    private User user;

    @InjectMocks
    private AuthService authService;

    private UUID userId;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
    }

    // --------------------------------------------------
    // register
    // --------------------------------------------------

    @Test
    void register_ShouldReturnAuthTokens_WhenRegistrationIsSuccessful() {
        // Arrange
        given(userService.register(NAME, EMAIL, PASSWORD))
                .willReturn(user);

        given(jwtService.generateAccessToken(user))
                .willReturn(ACCESS_TOKEN);

        given(refreshTokenService.create(user))
                .willReturn(REFRESH_TOKEN);

        // Act
        AuthTokensResponse result = authService.register(
                NAME,
                EMAIL,
                PASSWORD
        );

        // Assert
        assertThat(result).isNotNull();
        assertThat(result.accessToken()).isEqualTo(ACCESS_TOKEN);
        assertThat(result.refreshToken()).isEqualTo(REFRESH_TOKEN);
        assertThat(result.tokenType()).isEqualTo("Bearer");

        then(userService).should().register(NAME, EMAIL, PASSWORD);
        then(jwtService).should().generateAccessToken(user);
        then(refreshTokenService).should().create(user);
    }

    // --------------------------------------------------
    // login
    // --------------------------------------------------

    @Test
    void login_ShouldReturnAuthTokens_WhenCredentialsAreValid() {
        // Arrange
        given(userRepository.findByEmail(EMAIL))
                .willReturn(Optional.of(user));

        given(user.isActive()).willReturn(true);
        given(user.getPassword()).willReturn(ENCODED_PASSWORD);

        given(passwordEncoder.matches(PASSWORD, ENCODED_PASSWORD))
                .willReturn(true);

        given(jwtService.generateAccessToken(user))
                .willReturn(ACCESS_TOKEN);

        given(refreshTokenService.create(user))
                .willReturn(REFRESH_TOKEN);

        // Act
        AuthTokensResponse result = authService.login(EMAIL, PASSWORD);

        // Assert
        assertThat(result).isNotNull();
        assertThat(result.accessToken()).isEqualTo(ACCESS_TOKEN);
        assertThat(result.refreshToken()).isEqualTo(REFRESH_TOKEN);
        assertThat(result.tokenType()).isEqualTo("Bearer");

        then(userRepository).should().findByEmail(EMAIL);
        then(passwordEncoder).should().matches(PASSWORD, ENCODED_PASSWORD);
        then(jwtService).should().generateAccessToken(user);
        then(refreshTokenService).should().create(user);
    }

    @Test
    void login_ShouldNormalizeEmail_WhenEmailContainsWhitespaceAndUppercase() {
        // Arrange
        String inputEmail = "  JOHN@EXAMPLE.COM  ";

        given(userRepository.findByEmail(EMAIL))
                .willReturn(Optional.of(user));

        given(user.isActive()).willReturn(true);
        given(user.getPassword()).willReturn(ENCODED_PASSWORD);

        given(passwordEncoder.matches(PASSWORD, ENCODED_PASSWORD))
                .willReturn(true);

        given(jwtService.generateAccessToken(user))
                .willReturn(ACCESS_TOKEN);

        given(refreshTokenService.create(user))
                .willReturn(REFRESH_TOKEN);

        // Act
        AuthTokensResponse result = authService.login(inputEmail, PASSWORD);

        // Assert
        assertThat(result.accessToken()).isEqualTo(ACCESS_TOKEN);

        then(userRepository).should().findByEmail(EMAIL);
    }

    @Test
    void login_ShouldThrowException_WhenEmailIsNull() {
        // Act & Assert
        assertThatThrownBy(() -> authService.login(null, PASSWORD))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Invalid email or password.");

        verifyNoInteractions(
                userRepository,
                passwordEncoder,
                jwtService,
                refreshTokenService
        );
    }

    @Test
    void login_ShouldThrowException_WhenEmailIsBlank() {
        // Act & Assert
        assertThatThrownBy(() -> authService.login("   ", PASSWORD))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Invalid email or password.");

        verifyNoInteractions(
                userRepository,
                passwordEncoder,
                jwtService,
                refreshTokenService
        );
    }

    @Test
    void login_ShouldThrowException_WhenPasswordIsNull() {
        // Act & Assert
        assertThatThrownBy(() -> authService.login(EMAIL, null))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Invalid email or password.");

        verifyNoInteractions(
                userRepository,
                passwordEncoder,
                jwtService,
                refreshTokenService
        );
    }

    @Test
    void login_ShouldThrowException_WhenPasswordIsBlank() {
        // Act & Assert
        assertThatThrownBy(() -> authService.login(EMAIL, " "))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Invalid email or password.");

        verifyNoInteractions(
                userRepository,
                passwordEncoder,
                jwtService,
                refreshTokenService
        );
    }

    @Test
    void login_ShouldThrowException_WhenUserDoesNotExist() {
        // Arrange
        given(userRepository.findByEmail(EMAIL))
                .willReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> authService.login(EMAIL, PASSWORD))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Invalid email or password.");

        then(userRepository).should().findByEmail(EMAIL);

        verifyNoInteractions(
                passwordEncoder,
                jwtService,
                refreshTokenService
        );
    }

    @Test
    void login_ShouldThrowException_WhenPasswordIsIncorrect() {
        // Arrange
        given(userRepository.findByEmail(EMAIL))
                .willReturn(Optional.of(user));

        given(user.isActive()).willReturn(true);
        given(user.getPassword()).willReturn(ENCODED_PASSWORD);

        given(passwordEncoder.matches(PASSWORD, ENCODED_PASSWORD))
                .willReturn(false);

        // Act & Assert
        assertThatThrownBy(() -> authService.login(EMAIL, PASSWORD))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Invalid email or password.");

        then(passwordEncoder).should().matches(PASSWORD, ENCODED_PASSWORD);

        verifyNoInteractions(jwtService, refreshTokenService);
    }

    @Test
    void login_ShouldThrowException_WhenUserIsInactive() {
        // Arrange
        given(userRepository.findByEmail(EMAIL))
                .willReturn(Optional.of(user));

        given(user.isActive()).willReturn(false);

        // Act & Assert
        assertThatThrownBy(() -> authService.login(EMAIL, PASSWORD))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Invalid email or password.");

        then(userRepository).should().findByEmail(EMAIL);

        then(passwordEncoder).should(never())
                .matches(PASSWORD, ENCODED_PASSWORD);

        verifyNoInteractions(jwtService, refreshTokenService);
    }

    // --------------------------------------------------
    // logout
    // --------------------------------------------------

    @Test
    void logout_ShouldRevokeRefreshToken() {
        // Act
        authService.logout(REFRESH_TOKEN);

        // Assert
        then(refreshTokenService).should().revoke(REFRESH_TOKEN);
    }

    // --------------------------------------------------
    // logoutAll
    // --------------------------------------------------

    @Test
    void logoutAll_ShouldRevokeAllUserSessions() {
        // Act
        authService.logoutAll(userId);

        // Assert
        then(refreshTokenService).should().revokeAllByUserId(userId);
    }

    @Test
    void logoutAll_ShouldThrowException_WhenUserIdIsNull() {
        // Act & Assert
        assertThatThrownBy(() -> authService.logoutAll(null))
                .isInstanceOf(BusinessException.class)
                .hasMessage("User ID is required.");

        then(refreshTokenService).should(never())
                .revokeAllByUserId(null);
    }
}