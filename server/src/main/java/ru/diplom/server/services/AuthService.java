package ru.diplom.server.services;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.diplom.server.dto.auth.AuthResponse;
import ru.diplom.server.dto.auth.LoginRequest;
import ru.diplom.server.dto.auth.RefreshRequest;
import ru.diplom.server.dto.auth.RegisterRequest;
import ru.diplom.server.exceptions.ConflictException;
import ru.diplom.server.exceptions.ForbiddenException;
import ru.diplom.server.exceptions.ResourceNotFoundException;
import ru.diplom.server.mappers.UserMapper;
import ru.diplom.server.models.RefreshTokenEntity;
import ru.diplom.server.models.UserEntity;
import ru.diplom.server.repositories.RefreshTokenRepository;
import ru.diplom.server.repositories.UserRepository;
import ru.diplom.server.security.JwtService;

import java.time.Instant;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final UserMapper userMapper;

    @Value("${jwt.refresh-expiration}")
    private long refreshExpiration;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByUsername(request.username())) {
            throw new ConflictException("Username already taken: " + request.username());
        }
        if (userRepository.existsByEmail(request.email())) {
            throw new ConflictException("Email already registered: " + request.email());
        }

        UserEntity user = new UserEntity();
        user.setUsername(request.username());
        user.setEmail(request.email());
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setDisplayName(request.displayName());
        userRepository.save(user);

        return buildAuthResponse(user);
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        UserEntity user = userRepository.findByUsername(request.username())
                .orElseThrow(() -> new BadCredentialsException("Invalid credentials"));

        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new BadCredentialsException("Invalid credentials");
        }

        return buildAuthResponse(user);
    }

    @Transactional
    public AuthResponse refresh(RefreshRequest request) {
        RefreshTokenEntity token = refreshTokenRepository.findByToken(request.refreshToken())
                .orElseThrow(() -> new ForbiddenException("Refresh token not found"));

        if (token.isRevoked() || token.getExpiresAt().isBefore(Instant.now())) {
            throw new ForbiddenException("Refresh token is expired or revoked");
        }

        token.setRevoked(true);
        refreshTokenRepository.save(token);

        return buildAuthResponse(token.getUser());
    }

    @Transactional
    public void logout(String refreshToken) {
        refreshTokenRepository.findByToken(refreshToken).ifPresent(token -> {
            token.setRevoked(true);
            refreshTokenRepository.save(token);
        });
    }

    public UserEntity getCurrentUser(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private AuthResponse buildAuthResponse(UserEntity user) {
        String accessToken = jwtService.generateAccessToken(user);
        String refreshTokenValue = jwtService.generateRefreshToken();

        RefreshTokenEntity refreshToken = new RefreshTokenEntity();
        refreshToken.setToken(refreshTokenValue);
        refreshToken.setUser(user);
        refreshToken.setExpiresAt(Instant.now().plusMillis(refreshExpiration));
        refreshTokenRepository.save(refreshToken);

        return new AuthResponse(accessToken, refreshTokenValue, userMapper.toResponse(user));
    }
}
