package io.github.lucasmbc.personalfinance.security.config;

import io.github.lucasmbc.personalfinance.security.filter.JwtAuthenticationFilter;
import io.github.lucasmbc.personalfinance.security.jwt.JwtService;
import io.github.lucasmbc.personalfinance.security.userdetails.CustomUserDetails;
import io.github.lucasmbc.personalfinance.security.userdetails.CustomUserDetailsService;
import io.github.lucasmbc.personalfinance.user.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = TestSecurityController.class)
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class
})
class SecurityConfigIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService userDetailsService;

    private final String token = "valid.jwt.token";
    private final UUID userId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        reset(jwtService, userDetailsService);
    }

    @Test
    void shouldAllowAccessToPublicEndpointWithoutToken() throws Exception {

        mockMvc.perform(get("/api/v1/auth/test"))
                .andExpect(status().isOk())
                .andExpect(content().string("Public endpoint"));

        then(jwtService).shouldHaveNoInteractions();
        then(userDetailsService).shouldHaveNoInteractions();
    }

    @Test
    void shouldRejectAccessToProtectedEndpointWithoutToken() throws Exception {

        mockMvc.perform(get("/api/v1/protected/test"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectAccessWhenTokenIsInvalid() throws Exception {

        given(jwtService.validateToken(token)).willReturn(false);

        mockMvc.perform(
                        get("/api/v1/protected/test")
                                .header("Authorization", "Bearer " + token)
                )
                .andExpect(status().isUnauthorized());

        then(jwtService).should().validateToken(token);
        then(userDetailsService).shouldHaveNoInteractions();
    }

    @Test
    void shouldAllowAccessWhenTokenIsValid() throws Exception {

        // Given
        User user = mock(User.class);

        given(user.getId()).willReturn(userId);
        given(user.getName()).willReturn("Integration Test");
        given(user.getEmail()).willReturn("test@example.com");
        given(user.getPassword()).willReturn("encoded-password");
        given(user.isActive()).willReturn(true);

        CustomUserDetails userDetails = new CustomUserDetails(user);

        given(jwtService.validateToken(token)).willReturn(true);
        given(jwtService.getUserId(token)).willReturn(userId);
        given(userDetailsService.loadUserById(userId))
                .willReturn(userDetails);

        // When / Then
        mockMvc.perform(
                        get("/api/v1/protected/test")
                                .header("Authorization", "Bearer " + token)
                )
                .andExpect(status().isOk())
                .andExpect(content().string("test@example.com"));

        then(userDetailsService).should().loadUserById(userId);
    }

    @Test
    void shouldRejectAccessWhenUserIsInactive() throws Exception {

        // Given
        User user = mock(User.class);

        given(user.getId()).willReturn(userId);
        given(user.getName()).willReturn("Inactive User");
        given(user.getEmail()).willReturn("inactive@example.com");
        given(user.getPassword()).willReturn("encoded-password");
        given(user.isActive()).willReturn(false);

        CustomUserDetails userDetails = new CustomUserDetails(user);

        given(jwtService.validateToken(token)).willReturn(true);
        given(jwtService.getUserId(token)).willReturn(userId);
        given(userDetailsService.loadUserById(userId))
                .willReturn(userDetails);

        // When / Then
        mockMvc.perform(
                        get("/api/v1/protected/test")
                                .header("Authorization", "Bearer " + token)
                )
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectAccessWhenUserDoesNotExist() throws Exception {

        // Given
        given(jwtService.validateToken(token)).willReturn(true);
        given(jwtService.getUserId(token)).willReturn(userId);

        given(userDetailsService.loadUserById(userId))
                .willThrow(new UsernameNotFoundException("User not found."));

        // When / Then
        mockMvc.perform(
                        get("/api/v1/protected/test")
                                .header("Authorization", "Bearer " + token)
                )
                .andExpect(status().isUnauthorized());
    }
}