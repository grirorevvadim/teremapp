package ru.otus.teremapp.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import ru.otus.teremapp.dto.LoginRequest;
import ru.otus.teremapp.exception.InvalidCredentialsException;
import ru.otus.teremapp.model.Role;
import ru.otus.teremapp.model.User;
import ru.otus.teremapp.repository.UserRepository;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final User USER = new User(42L, "Anna", "anna@test", "stored-hash", Role.USER);

    @Mock
    private UserRepository userRepository;

    @Mock
    private JwtService jwtService;

    @Mock
    private PasswordEncoder encoder;

    @InjectMocks
    private AuthService authService;

    @Test
    void returnsTokenForValidCredentials() {
        when(userRepository.findByEmail("anna@test")).thenReturn(Optional.of(USER));
        when(encoder.matches("secret", "stored-hash")).thenReturn(true);
        when(jwtService.createToken(42L)).thenReturn("jwt-token");

        assertThat(authService.login(new LoginRequest("anna@test", "secret")).token()).isEqualTo("jwt-token");
    }

    @Test
    void rejectsWrongPassword() {
        when(userRepository.findByEmail("anna@test")).thenReturn(Optional.of(USER));
        when(encoder.matches("wrong", "stored-hash")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(new LoginRequest("anna@test", "wrong")))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("Invalid credentials");
        verifyNoInteractions(jwtService);
    }

    @Test
    void rejectsUnknownEmailWithSameMessageAsWrongPassword() {
        when(userRepository.findByEmail("nobody@test")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(new LoginRequest("nobody@test", "secret")))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("Invalid credentials");
        verifyNoInteractions(encoder, jwtService);
    }

    @Test
    void looksUserUpByTheRequestedEmail() {
        when(userRepository.findByEmail("anna@test")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(new LoginRequest("anna@test", "secret")))
                .isInstanceOf(InvalidCredentialsException.class);
        verify(userRepository).findByEmail("anna@test");
    }
}
