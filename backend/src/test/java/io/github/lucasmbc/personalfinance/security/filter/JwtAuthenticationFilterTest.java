package io.github.lucasmbc.personalfinance.security.filter;

import io.github.lucasmbc.personalfinance.security.jwt.JwtService;
import io.github.lucasmbc.personalfinance.security.userdetails.CustomUserDetails;
import io.github.lucasmbc.personalfinance.security.userdetails.CustomUserDetailsService;
import io.github.lucasmbc.personalfinance.user.entity.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

    @Mock
    private JwtService jwtService;

    @Mock
    private CustomUserDetailsService userDetailsService;

    @InjectMocks
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    private MockHttpServletRequest request;
    private MockHttpServletResponse response;
    private MockFilterChain filterChain;

    private final String token = "valid.jwt.token";
    private final UUID userId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        request = new MockHttpServletRequest();
        response = new MockHttpServletResponse();
        filterChain = new MockFilterChain();

        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void doFilterInternal_ShouldContinueWithoutAuthentication_WhenAuthorizationHeaderIsMissing()
            throws Exception {

        // When
        executeFilter();

        // Then
        assertThat(SecurityContextHolder.getContext().getAuthentication())
                .isNull();

        then(jwtService).shouldHaveNoInteractions();
        then(userDetailsService).shouldHaveNoInteractions();

        assertThat(filterChain.getRequest()).isSameAs(request);
    }

    @Test
    void doFilterInternal_ShouldContinueWithoutAuthentication_WhenAuthorizationHeaderDoesNotUseBearerPrefix()
            throws Exception {

        // Given
        request.addHeader("Authorization", "Basic some-token");

        // When
        executeFilter();

        // Then
        assertThat(SecurityContextHolder.getContext().getAuthentication())
                .isNull();

        then(jwtService).shouldHaveNoInteractions();
        then(userDetailsService).shouldHaveNoInteractions();

        assertThat(filterChain.getRequest()).isSameAs(request);
    }

    @Test
    void doFilterInternal_ShouldNotAuthenticate_WhenTokenIsInvalid()
            throws Exception {

        // Given
        request.addHeader("Authorization", "Bearer " + token);

        given(jwtService.validateToken(token)).willReturn(false);

        // When
        executeFilter();

        // Then
        assertThat(SecurityContextHolder.getContext().getAuthentication())
                .isNull();

        then(jwtService).should().validateToken(token);
        then(jwtService).shouldHaveNoMoreInteractions();
        then(userDetailsService).shouldHaveNoInteractions();

        assertThat(filterChain.getRequest()).isSameAs(request);
    }

    @Test
    void doFilterInternal_ShouldAuthenticateUser_WhenTokenIsValid()
            throws Exception {

        // Given
        request.addHeader("Authorization", "Bearer " + token);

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

        // When
        executeFilter();

        // Then
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        assertThat(authentication).isNotNull();
        assertThat(authentication.isAuthenticated()).isTrue();
        assertThat(authentication.getPrincipal())
                .isInstanceOf(CustomUserDetails.class);

        CustomUserDetails authenticatedUser =
                (CustomUserDetails) authentication.getPrincipal();

        assertThat(authenticatedUser.getId()).isEqualTo(userId);
        assertThat(authenticatedUser.getEmail())
                .isEqualTo("test@example.com");

        assertThat(authentication.getAuthorities())
                .extracting("authority")
                .containsExactly("ROLE_USER");

        then(jwtService).should().validateToken(token);
        then(jwtService).should().getUserId(token);
        then(userDetailsService).should().loadUserById(userId);

        assertThat(filterChain.getRequest()).isSameAs(request);
    }

    @Test
    void doFilterInternal_ShouldNotAuthenticate_WhenUserIsInactive()
            throws Exception {

        // Given
        request.addHeader("Authorization", "Bearer " + token);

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

        // When
        executeFilter();

        // Then
        assertThat(SecurityContextHolder.getContext().getAuthentication())
                .isNull();

        then(userDetailsService).should().loadUserById(userId);

        assertThat(filterChain.getRequest()).isSameAs(request);
    }

    @Test
    void doFilterInternal_ShouldNotAuthenticate_WhenUserDoesNotExist()
            throws Exception {

        // Given
        request.addHeader("Authorization", "Bearer " + token);

        given(jwtService.validateToken(token)).willReturn(true);
        given(jwtService.getUserId(token)).willReturn(userId);

        given(userDetailsService.loadUserById(userId))
                .willThrow(new UsernameNotFoundException("User not found."));

        // When
        executeFilter();

        // Then
        assertThat(SecurityContextHolder.getContext().getAuthentication())
                .isNull();

        then(userDetailsService).should().loadUserById(userId);

        assertThat(filterChain.getRequest()).isSameAs(request);
    }

    @Test
    void doFilterInternal_ShouldNotLoadUserAgain_WhenAuthenticationAlreadyExists()
            throws Exception {

        // Given
        request.addHeader("Authorization", "Bearer " + token);

        Authentication existingAuthentication = mock(Authentication.class);

        SecurityContextHolder.getContext()
                .setAuthentication(existingAuthentication);

        given(jwtService.validateToken(token)).willReturn(true);

        // When
        executeFilter();

        // Then
        assertThat(SecurityContextHolder.getContext().getAuthentication())
                .isSameAs(existingAuthentication);

        then(jwtService).should().validateToken(token);
        then(jwtService).shouldHaveNoMoreInteractions();
        then(userDetailsService).shouldHaveNoInteractions();

        assertThat(filterChain.getRequest()).isSameAs(request);
    }

    private void executeFilter() throws Exception {
        jwtAuthenticationFilter.doFilter(
                request,
                response,
                filterChain
        );
    }
}