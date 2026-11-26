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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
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
    private MyUserDetailsService userDetailsService;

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
        verifyNoInteractions(passwordEncoder, jwtService);
    }

    @Test
    void loginReturnsTokenForValidCredentials() {
        LoginRequest request = new LoginRequest(" Buyer@Example.com ", "password123");
        CustomUserDetails userDetails =
                new CustomUserDetails(1L, "buyer@example.com", "encoded-password", "BUYER");
        when(userDetailsService.loadUserByUsername("buyer@example.com")).thenReturn(userDetails);
        when(passwordEncoder.matches("password123", "encoded-password")).thenReturn(true);
        when(jwtService.generateAccessToken(userDetails)).thenReturn("access-token");

        AuthResponse response = authenticationService.login(request);

        assertThat(response.accessToken()).isEqualTo("access-token");
        verify(userDetailsService).loadUserByUsername("buyer@example.com");
        verify(passwordEncoder).matches("password123", "encoded-password");
    }

    @Test
    void loginThrowsWhenUserNotFound() {
        LoginRequest request = new LoginRequest("buyer@example.com", "password123");
        when(userDetailsService.loadUserByUsername("buyer@example.com"))
                .thenThrow(new UsernameNotFoundException("user not found"));

        assertThatThrownBy(() -> authenticationService.login(request))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("Invalid email or password");

        verifyNoInteractions(passwordEncoder, jwtService);
    }

    @Test
    void loginThrowsWhenPasswordDoesNotMatch() {
        LoginRequest request = new LoginRequest("buyer@example.com", "wrong-password");
        CustomUserDetails userDetails =
                new CustomUserDetails(1L, "buyer@example.com", "encoded-password", "BUYER");
        when(userDetailsService.loadUserByUsername("buyer@example.com")).thenReturn(userDetails);
        when(passwordEncoder.matches("wrong-password", "encoded-password")).thenReturn(false);

        assertThatThrownBy(() -> authenticationService.login(request))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("Invalid email or password");

        verify(jwtService, never()).generateAccessToken(any());
    }
}
