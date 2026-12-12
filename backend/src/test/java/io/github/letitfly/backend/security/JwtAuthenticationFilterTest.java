package io.github.letitfly.backend.security;

import io.github.letitfly.backend.auth.AuthenticatedUser;
import io.github.letitfly.backend.auth.internal.security.CustomUserDetails;
import io.github.letitfly.backend.auth.internal.security.JwtProperties;
import io.github.letitfly.backend.auth.internal.filter.JwtAuthenticationFilter;
import io.github.letitfly.backend.auth.internal.service.JwtService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class JwtAuthenticationFilterTest {
    private static final String SECRET = "test-secret-key-for-jwt-filter-unit-tests-42";

    private JwtService jwtService;
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService(new JwtProperties(SECRET, Duration.ofMinutes(15)));
        jwtAuthenticationFilter = new JwtAuthenticationFilter(jwtService);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void authenticatesRequestWithValidToken() throws Exception {
        String token = jwtService.generateAccessToken(userDetails());
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        MockFilterChain filterChain = new MockFilterChain();

        jwtAuthenticationFilter.doFilter(request, new MockHttpServletResponse(), filterChain);

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertThat(authentication).isNotNull();
        assertThat(authentication.getPrincipal()).isEqualTo(new AuthenticatedUser(42L));
        assertThat(authentication.getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .containsExactly("ROLE_BUYER");
        assertThat(filterChain.getRequest()).isSameAs(request);
    }

    @Test
    void doesNotAuthenticateWithoutAuthorizationHeader() throws Exception {
        MockFilterChain filterChain = new MockFilterChain();

        jwtAuthenticationFilter.doFilter(
                new MockHttpServletRequest(), new MockHttpServletResponse(), filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        assertThat(filterChain.getRequest()).isNotNull();
    }

    @Test
    void doesNotAuthenticateWithMalformedToken() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer not-a-jwt");

        jwtAuthenticationFilter.doFilter(
                request, new MockHttpServletResponse(), new MockFilterChain());

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    void doesNotAuthenticateWithExpiredToken() throws Exception {
        JwtService expiredJwtService =
                new JwtService(new JwtProperties(SECRET, Duration.ofMinutes(-1)));
        String token = expiredJwtService.generateAccessToken(userDetails());
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer " + token);

        jwtAuthenticationFilter.doFilter(
                request, new MockHttpServletResponse(), new MockFilterChain());

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    private CustomUserDetails userDetails() {
        return new CustomUserDetails(42L, "buyer@example.com", "password-hash", "BUYER");
    }
}
