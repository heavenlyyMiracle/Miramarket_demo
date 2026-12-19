package uz.miramarket.miramarket.auth.service;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.miramarket.miramarket.auth.dto.LoginRequest;
import uz.miramarket.miramarket.auth.dto.LogoutRequest;
import uz.miramarket.miramarket.auth.dto.TokenResponse;
import uz.miramarket.miramarket.auth.entity.RefreshToken;
import uz.miramarket.miramarket.auth.repository.RefreshTokenRepository;
import uz.miramarket.miramarket.common.exception.exceptions.UserBlockedException;
import uz.miramarket.miramarket.common.exception.exceptions.UsernameOrEmailTakenException;
import uz.miramarket.miramarket.security.jwt.JwtService;
import uz.miramarket.miramarket.user.dto.RegisterRequest;
import uz.miramarket.miramarket.user.entity.User;
import uz.miramarket.miramarket.user.enums.Role;
import uz.miramarket.miramarket.user.enums.Status;
import uz.miramarket.miramarket.user.repository.UserRepository;
import uz.miramarket.miramarket.user.service.UserService;

import java.time.Instant;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final RefreshTokenRepository refreshTokenRepository;
    private final UserService userService;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;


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

        return tokenService.issueTokens(user);
    }


    @Transactional
    public TokenResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.username(), request.password()));
        User user = userService.getByUsername(request.username());

        if (user.getStatus() == Status.BLOCKED) {
            throw new UserBlockedException("User blocked");
        }

        return tokenService.issueTokens(user);
    }


    @Transactional
    public void logout(LogoutRequest refreshToken) {
        refreshTokenRepository.findByTokenHash(tokenService.hash(refreshToken.refreshToken()))
                .ifPresent(t -> t.setRevoked(true));
    }

    public void logoutAllDevices(LogoutRequest refreshToken) {

        Optional<RefreshToken> byTokenHash = refreshTokenRepository.findByTokenHash(tokenService.hash(refreshToken.refreshToken()));
        byTokenHash.ifPresent( token -> {
            String username = token.getUsername();
            tokenService.revokeAll(username);
        } );

    }
}