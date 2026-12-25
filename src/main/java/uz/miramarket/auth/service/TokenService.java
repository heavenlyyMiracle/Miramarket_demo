package uz.miramarket.auth.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.miramarket.auth.api.RefreshRequest;
import uz.miramarket.auth.api.TokenResponse;
import uz.miramarket.auth.domain.RefreshToken;
import uz.miramarket.auth.exception.InvalidTokenException;
import uz.miramarket.auth.exception.RefreshTokenReuseException;
import uz.miramarket.auth.exception.UserBlockedException;
import uz.miramarket.auth.repository.RefreshTokenRepository;
import uz.miramarket.security.jwt.JwtService;
import uz.miramarket.security.jwt.TokenData;
import uz.miramarket.user.domain.Status;
import uz.miramarket.user.domain.User;
import uz.miramarket.user.service.UserService;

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
        if (user.getStatus() != Status.ACTIVE) {
            throw new UserBlockedException("User blocked");
        }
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
        TokenData tokenData = jwtService.extractData(refreshToken);

        RefreshToken stored = refreshTokenRepository.findByTokenHash(hash(refreshToken))
                .orElseThrow(InvalidTokenException::new);

        if (!"refresh".equals(tokenData.type())) {
            throw new InvalidTokenException();
        }

        if (stored.isRevoked()) {
            revokeAll(stored.getUsername());
            throw new RefreshTokenReuseException();
        }

        User user = userService.getByUsername(tokenData.username());
        if (user.getStatus() != Status.ACTIVE) {
            throw new InvalidTokenException();
        }

        stored.setRevoked(true);
        return issueTokens(user);
    }

    public void revokeAll(String username) {
        refreshTokenRepository.revokeAllByUsername(username);
    }
}
