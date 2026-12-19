package uz.miramarket.miramarket.auth.service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.miramarket.miramarket.auth.dto.RefreshRequest;
import uz.miramarket.miramarket.auth.dto.TokenResponse;
import uz.miramarket.miramarket.auth.entity.RefreshToken;
import uz.miramarket.miramarket.auth.repository.RefreshTokenRepository;
import uz.miramarket.miramarket.common.exception.exceptions.InvalidTokenException;
import uz.miramarket.miramarket.common.exception.exceptions.RefreshTokenReuseException;
import uz.miramarket.miramarket.security.jwt.JwtService;
import uz.miramarket.miramarket.user.entity.User;
import uz.miramarket.miramarket.user.enums.Status;
import uz.miramarket.miramarket.user.service.UserService;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

@Service
@RequiredArgsConstructor
public class TokenService {


    private final JwtService jwtService;
    private final RefreshTokenRepository refreshTokenRepository;
    private final UserService userService;

    public String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }

    }

    public TokenResponse issueTokens(User user) {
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

    @Transactional(noRollbackFor = RefreshTokenReuseException.class)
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
            revokeAll(stored.getUsername());
            throw new RefreshTokenReuseException();
        }

        User user = userService.getByUsername(claims.getSubject());
        if (user.getStatus() != Status.ACTIVE) {
            throw new InvalidTokenException();
        }

        stored.setRevoked(true);
        return issueTokens(user);
    }

    @Transactional
    public void revokeAll(String username) {
        refreshTokenRepository.revokeAllByUsername(username);
    }


}
