package ru.otus.teremapp.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import ru.otus.teremapp.dto.LoginRequest;
import ru.otus.teremapp.dto.LoginResponse;
import ru.otus.teremapp.exception.InvalidCredentialsException;
import ru.otus.teremapp.model.User;
import ru.otus.teremapp.repository.UserRepository;

@Service
public class AuthService {
    private final UserRepository userRepository;
    private final JwtService jwtService;
    private final PasswordEncoder encoder;

    public AuthService(UserRepository userRepository, JwtService jwtService, PasswordEncoder encoder) {
        this.userRepository = userRepository;
        this.jwtService = jwtService;
        this.encoder = encoder;
    }

    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.email())
                .filter(u -> encoder.matches(request.password(), u.passwordHash()))
                .orElseThrow(() -> new InvalidCredentialsException("Invalid credentials"));
        return new LoginResponse(jwtService.createToken(user.id()));
    }
}
