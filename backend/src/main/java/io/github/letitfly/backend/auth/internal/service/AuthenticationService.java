package io.github.letitfly.backend.auth.internal.service;

import io.github.letitfly.backend.auth.EmailAlreadyExistsException;
import io.github.letitfly.backend.auth.InvalidCredentialsException;
import io.github.letitfly.backend.auth.internal.dto.AuthResponse;
import io.github.letitfly.backend.auth.internal.dto.LoginRequest;
import io.github.letitfly.backend.auth.internal.dto.RegisterRequest;
import io.github.letitfly.backend.auth.internal.entity.User;
import io.github.letitfly.backend.auth.internal.repository.UserRepository;
import io.github.letitfly.backend.auth.internal.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AuthenticationService {
    private static final String DEFAULT_ROLE = "BUYER";

    private final UserRepository userRepository;
    private final AuthenticationManager authenticationManager;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = normalizeEmail(request.email());
        if (userRepository.existsByEmail(email)) {
            throw new EmailAlreadyExistsException(email);
        }

        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(DEFAULT_ROLE);
        user.setCreatedAt(Instant.now());
        userRepository.save(user);

        return new AuthResponse(jwtService.generateAccessToken(new CustomUserDetails(user)));
    }

    public AuthResponse login(LoginRequest request) {
        try {
            Authentication authentication = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(
                            normalizeEmail(request.email()), request.password()));

            CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
            return new AuthResponse(jwtService.generateAccessToken(userDetails));
        } catch (AuthenticationException exception) {
            throw new InvalidCredentialsException();
        }
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
