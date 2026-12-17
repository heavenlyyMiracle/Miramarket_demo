package uz.miramarket.miramarket.auth.service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import uz.miramarket.miramarket.auth.dto.LoginRequest;
import uz.miramarket.miramarket.auth.dto.LogoutRequest;
import uz.miramarket.miramarket.auth.dto.RefreshRequest;
import uz.miramarket.miramarket.auth.dto.TokenResponse;
import uz.miramarket.miramarket.auth.entity.RefreshToken;
import uz.miramarket.miramarket.auth.repository.RefreshTokenRepository;
import uz.miramarket.miramarket.common.exception.exceptions.InvalidTokenException;
import uz.miramarket.miramarket.common.exception.exceptions.UserBlockedException;
import uz.miramarket.miramarket.common.exception.exceptions.UsernameOrEmailTakenException;
import uz.miramarket.miramarket.security.jwt.JwtService;
import uz.miramarket.miramarket.user.dto.RegisterRequest;
import uz.miramarket.miramarket.user.enums.Role;
import uz.miramarket.miramarket.user.enums.Status;
import uz.miramarket.miramarket.user.entity.User;
import uz.miramarket.miramarket.user.repository.UserRepository;
import uz.miramarket.miramarket.user.service.UserService;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final RefreshTokenRepository refreshTokenRepository;
    private final UserService userService;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public TokenResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.username(), request.password()));
        User user = userService.getByUsername(request.username());

        if (user.getStatus() == Status.BLOCKED) {
            throw new UserBlockedException("User blocked");
        }

        return issueTokens(user);
    }

    @Transactional
    public TokenResponse refresh(RefreshRequest refreshTokenRequest) {

        String refreshToken = refreshTokenRequest.refreshToken();

        Claims claims;
        try {
            claims = jwtService.parseToken(refreshToken);
        } catch (JwtException | IllegalArgumentException e) {
            throw new InvalidTokenException();
        }

        if (!"refresh".equals(claims.get("type", String.class))) {
            throw new InvalidTokenException();
        }

        RefreshToken stored = refreshTokenRepository.findByTokenHash(hash(refreshToken))
                .orElseThrow(InvalidTokenException::new);

        if (stored.isRevoked()) {
            refreshTokenRepository.revokeAllByUsername(stored.getUsername());
            throw new InvalidTokenException();
        }

        User user = userService.getByUsername(claims.getSubject());
        if (user.getStatus() != Status.ACTIVE) {
            throw new InvalidTokenException();
        }

        stored.setRevoked(true);
        return issueTokens(user);
    }

    @Transactional
    public void logout(LogoutRequest refreshToken) {
        refreshTokenRepository.findByTokenHash(hash(refreshToken.refreshToken()))
                .ifPresent(t -> t.setRevoked(true));
    }

    @Transactional
    public TokenResponse register(RegisterRequest registerRequest) {

        boolean existsByUsernameOrEmail = userRepository
                .existsByUsernameOrEmail(registerRequest.username(), registerRequest.email());

        if (existsByUsernameOrEmail) {
            throw new UsernameOrEmailTakenException("Username or email already exists");
        }

        User user = User.builder()
                .username(registerRequest.username())
                .email(registerRequest.email())
                .passwordHash(passwordEncoder.encode(registerRequest.password()))
                .status(Status.ACTIVE)
                .role(Role.ROLE_USER)
                .createdAt(Instant.now())
                .build();

        userRepository.save(user);

        return issueTokens(user);
    }

    private TokenResponse issueTokens(User user) {
        String access = jwtService.generateAccessToken(user);
        String refresh = jwtService.generateRefreshToken(user);

        RefreshToken entity = new RefreshToken();
        entity.setUsername(user.getUsername());
        entity.setTokenHash(hash(refresh));
        entity.setExpiresAt(jwtService.parseToken(refresh).getExpiration().toInstant());
        entity.setRevoked(false);
        refreshTokenRepository.save(entity);

        return new TokenResponse(access, refresh);
    }

    private String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}