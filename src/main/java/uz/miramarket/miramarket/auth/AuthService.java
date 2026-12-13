package uz.miramarket.miramarket.auth;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;
import uz.miramarket.miramarket.common.exception.exceptions.InvalidTokenException;
import uz.miramarket.miramarket.jwt.JwtService;
import uz.miramarket.miramarket.jwt.RefreshToken;
import uz.miramarket.miramarket.jwt.RefreshTokenRepository;
import uz.miramarket.miramarket.jwt.TokenResponse;
import uz.miramarket.miramarket.user.Status;
import uz.miramarket.miramarket.user.User;
import uz.miramarket.miramarket.user.UserService;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final RefreshTokenRepository refreshTokenRepository;
    private final UserService userService;      // нужен getByUsername(...)

    @Transactional
    public TokenResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.username(), request.password()));
        User user = userService.getByUsername(request.username());
        return issueTokens(user);
    }

    @Transactional
    public TokenResponse refresh(String refreshToken) {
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

        stored.setRevoked(true);

        User user = userService.getByUsername(claims.getSubject());
        if (user.getStatus() != Status.ACTIVE) {
            throw new InvalidTokenException();
        }
        return issueTokens(user);
    }

    @Transactional
    public void logout(String refreshToken) {
        refreshTokenRepository.findByTokenHash(hash(refreshToken))
                .ifPresent(t -> t.setRevoked(true));
    }

    private TokenResponse issueTokens(User user) {
        String access = jwtService.generateAccessToken(user);
        String refresh = jwtService.generateRefreshToken(user);

        RefreshToken entity = new RefreshToken();
        entity.setUsername(user.getUsername());
        entity.setTokenHash(hash(refresh));
        entity.setExpiresAt(jwtService.parseToken(refresh).getExpiration().toInstant());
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
