package io.github.lucasmbc.personalfinance.security.config;

import io.github.lucasmbc.personalfinance.security.userdetails.CustomUserDetails;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TestSecurityController {

    @GetMapping("/api/v1/auth/test")
    public String publicEndpoint() {
        return "Public endpoint";
    }

    @GetMapping(
            value = "/api/v1/protected/test",
            produces = MediaType.TEXT_PLAIN_VALUE
    )
    public String protectedEndpoint(
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return userDetails.getEmail();
    }
}
