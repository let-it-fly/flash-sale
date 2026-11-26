package io.github.letitfly.backend.service;

import io.github.letitfly.backend.dto.AuthResponse;
import io.github.letitfly.backend.dto.LoginRequest;
import io.github.letitfly.backend.dto.RegisterRequest;
import io.github.letitfly.backend.entity.User;
import io.github.letitfly.backend.exception.EmailAlreadyExistsException;
import io.github.letitfly.backend.exception.InvalidCredentialsException;
import io.github.letitfly.backend.repository.UserRepository;
import io.github.letitfly.backend.security.CustomUserDetails;
import io.github.letitfly.backend.security.JwtService;
import io.github.letitfly.backend.security.MyUserDetailsService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthenticationService {
    private static final String DEFAULT_ROLE = "BUYER";

    private final UserRepository userRepository;
    private final MyUserDetailsService userDetailsService;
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
        String email = normalizeEmail(request.email());

        CustomUserDetails userDetails;
        try {
            userDetails = userDetailsService.loadUserByUsername(email);
        } catch (UsernameNotFoundException exception) {
            throw new InvalidCredentialsException();
        }

        if (!passwordEncoder.matches(request.password(), userDetails.getPassword())) {
            throw new InvalidCredentialsException();
        }

        return new AuthResponse(jwtService.generateAccessToken(userDetails));
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
