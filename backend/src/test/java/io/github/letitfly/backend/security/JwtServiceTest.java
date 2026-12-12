package io.github.letitfly.backend.security;

import io.github.letitfly.backend.auth.internal.security.CustomUserDetails;
import io.github.letitfly.backend.auth.internal.security.JwtProperties;
import io.github.letitfly.backend.auth.internal.service.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {
    private static final String SECRET = "test-secret-key-for-jwt-service-unit-tests-42";
    private static final CustomUserDetails USER =
            new CustomUserDetails(42L, "buyer@example.com", "password-hash", "BUYER");

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService(new JwtProperties(SECRET, Duration.ofMinutes(15)));
    }

    @Test
    void generatesTokenWithUserIdEmailAndRole() {
        String token = jwtService.generateAccessToken(USER);

        assertThat(jwtService.extractUserId(token)).isEqualTo(42L);
        assertThat(jwtService.extractEmail(token)).isEqualTo("buyer@example.com");
        assertThat(jwtService.extractRole(token)).isEqualTo("BUYER");
        assertThat(jwtService.parseToken(token).getSubject()).isEqualTo("42");
        assertThat(jwtService.isTokenValid(token)).isTrue();
    }

    @Test
    void rejectsExpiredToken() {
        JwtService shortLivedJwtService =
                new JwtService(new JwtProperties(SECRET, Duration.ofMinutes(-1)));

        String token = shortLivedJwtService.generateAccessToken(USER);

        assertThat(jwtService.isTokenValid(token)).isFalse();
    }

    @Test
    void rejectsTokenSignedWithAnotherKey() {
        JwtService foreignJwtService = new JwtService(
                new JwtProperties("another-secret-key-used-to-sign-foreign-tokens", Duration.ofMinutes(15)));

        String token = foreignJwtService.generateAccessToken(USER);

        assertThat(jwtService.isTokenValid(token)).isFalse();
    }

    @Test
    void rejectsMalformedToken() {
        assertThat(jwtService.isTokenValid("not-a-jwt")).isFalse();
    }
}
