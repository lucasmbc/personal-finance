package io.github.lucasmbc.personalfinance.auth.service;

import io.github.lucasmbc.personalfinance.auth.dto.response.AuthTokensResponse;
import io.github.lucasmbc.personalfinance.common.exception.BusinessException;
import io.github.lucasmbc.personalfinance.refreshtoken.result.RefreshTokenRotation;
import io.github.lucasmbc.personalfinance.refreshtoken.service.RefreshTokenService;
import io.github.lucasmbc.personalfinance.security.jwt.JwtService;
import io.github.lucasmbc.personalfinance.user.entity.User;
import io.github.lucasmbc.personalfinance.user.repository.UserRepository;
import io.github.lucasmbc.personalfinance.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final String INVALID_CREDENTIALS =
            "Invalid email or password.";

    private final UserService userService;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;

    @Transactional
    public AuthTokensResponse register(
            String name,
            String email,
            String password
    ) {
        User user = userService.register(name, email, password);

        return generateTokens(user);
    }

    @Transactional
    public AuthTokensResponse login(String email, String password) {

        if (email == null || email.isBlank()
                || password == null || password.isBlank()) {
            throw new BusinessException(INVALID_CREDENTIALS);
        }

        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);

        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new BusinessException(INVALID_CREDENTIALS));

        if (!user.isActive()
                || !passwordEncoder.matches(password, user.getPassword())) {
            throw new BusinessException(INVALID_CREDENTIALS);
        }

        return generateTokens(user);
    }

    @Transactional
    public AuthTokensResponse refresh(String refreshToken) {

        RefreshTokenRotation rotation =
                refreshTokenService.rotate(refreshToken);

        String accessToken = jwtService.generateAccessToken(
                rotation.user()
        );

        return new AuthTokensResponse(
                accessToken,
                rotation.refreshToken(),
                "Bearer"
        );
    }

    @Transactional
    public void logout(String refreshToken) {
        refreshTokenService.revoke(refreshToken);
    }

    @Transactional
    public void logoutAll(UUID userId) {
        if (userId == null) {
            throw new BusinessException("User ID is required.");
        }

        refreshTokenService.revokeAllByUserId(userId);
    }

    private AuthTokensResponse generateTokens(User user) {

        String accessToken = jwtService.generateAccessToken(user);

        String refreshToken = refreshTokenService.create(user);

        return new AuthTokensResponse(
                accessToken,
                refreshToken,
                "Bearer"
        );
    }
}
