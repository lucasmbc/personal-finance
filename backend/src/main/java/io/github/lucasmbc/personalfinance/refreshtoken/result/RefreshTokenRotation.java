package io.github.lucasmbc.personalfinance.refreshtoken.result;

import io.github.lucasmbc.personalfinance.user.entity.User;

public record RefreshTokenRotation(
        User user,
        String refreshToken
) {
}
