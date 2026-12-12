package io.github.letitfly.backend.service;

import io.github.letitfly.backend.auth.internal.service.AuthenticationService;
import io.github.letitfly.backend.auth.internal.dto.AuthResponse;
import io.github.letitfly.backend.auth.internal.dto.LoginRequest;
import io.github.letitfly.backend.auth.internal.dto.RegisterRequest;
import io.github.letitfly.backend.entity.User;
import io.github.letitfly.backend.exception.EmailAlreadyExistsException;
import io.github.letitfly.backend.exception.InvalidCredentialsException;
import io.github.letitfly.backend.repository.UserRepository;
import io.github.letitfly.backend.auth.internal.security.CustomUserDetails;
import io.github.letitfly.backend.auth.internal.service.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthenticationServiceTest {
    @Mock
    private UserRepository userRepository;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthenticationService authenticationService;

    @Test
    void registerSavesUserAndReturnsToken() {
        RegisterRequest request = new RegisterRequest(" Buyer@Example.com ", "password123");
        when(userRepository.existsByEmail("buyer@example.com")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("encoded-password");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(1L);
            return user;
        });
        when(jwtService.generateAccessToken(any(CustomUserDetails.class))).thenReturn("access-token");

        AuthResponse response = authenticationService.register(request);

        assertThat(response.accessToken()).isEqualTo("access-token");

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        User savedUser = userCaptor.getValue();
        assertThat(savedUser.getEmail()).isEqualTo("buyer@example.com");
        assertThat(savedUser.getPasswordHash()).isEqualTo("encoded-password");
        assertThat(savedUser.getRole()).isEqualTo("BUYER");
        assertThat(savedUser.getCreatedAt()).isNotNull();

        ArgumentCaptor<CustomUserDetails> userDetailsCaptor =
                ArgumentCaptor.forClass(CustomUserDetails.class);
        verify(jwtService).generateAccessToken(userDetailsCaptor.capture());
        assertThat(userDetailsCaptor.getValue().getId()).isEqualTo(1L);
        assertThat(userDetailsCaptor.getValue().getEmail()).isEqualTo("buyer@example.com");
        assertThat(userDetailsCaptor.getValue().getRole()).isEqualTo("BUYER");
    }

    @Test
    void registerThrowsWhenEmailAlreadyExists() {
        RegisterRequest request = new RegisterRequest("buyer@example.com", "password123");
        when(userRepository.existsByEmail("buyer@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authenticationService.register(request))
                .isInstanceOf(EmailAlreadyExistsException.class)
                .hasMessageContaining("buyer@example.com");

        verify(userRepository, never()).save(any());
        verifyNoInteractions(passwordEncoder, authenticationManager, jwtService);
    }

    @Test
    void loginReturnsTokenForValidCredentials() {
        LoginRequest request = new LoginRequest(" Buyer@Example.com ", "password123");
        CustomUserDetails userDetails =
                new CustomUserDetails(1L, "buyer@example.com", "encoded-password", "BUYER");
        Authentication authentication = new UsernamePasswordAuthenticationToken(
                userDetails, null, userDetails.getAuthorities());
        when(authenticationManager.authenticate(any(Authentication.class))).thenReturn(authentication);
        when(jwtService.generateAccessToken(userDetails)).thenReturn("access-token");

        AuthResponse response = authenticationService.login(request);

        assertThat(response.accessToken()).isEqualTo("access-token");

        ArgumentCaptor<Authentication> authenticationCaptor =
                ArgumentCaptor.forClass(Authentication.class);
        verify(authenticationManager).authenticate(authenticationCaptor.capture());
        Authentication capturedAuthentication = authenticationCaptor.getValue();
        assertThat(capturedAuthentication.getPrincipal()).isEqualTo("buyer@example.com");
        assertThat(capturedAuthentication.getCredentials()).isEqualTo("password123");
    }

    @Test
    void loginThrowsWhenAuthenticationFails() {
        LoginRequest request = new LoginRequest("buyer@example.com", "wrong-password");
        when(authenticationManager.authenticate(any(Authentication.class)))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        assertThatThrownBy(() -> authenticationService.login(request))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("Invalid email or password");

        verifyNoInteractions(jwtService);
    }

    @Test
    void loginConvertsAccountStatusExceptionToInvalidCredentials() {
        LoginRequest request = new LoginRequest("buyer@example.com", "password123");
        when(authenticationManager.authenticate(any(Authentication.class)))
                .thenThrow(new DisabledException("Account disabled"));

        assertThatThrownBy(() -> authenticationService.login(request))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("Invalid email or password");

        verifyNoInteractions(jwtService);
    }
}
