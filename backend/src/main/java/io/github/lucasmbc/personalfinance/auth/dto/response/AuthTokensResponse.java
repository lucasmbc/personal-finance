package io.github.lucasmbc.personalfinance.auth.dto.response;

public record AuthTokensResponse(
        String accessToken,
        String refreshToken,
        String tokenType
) {
}
