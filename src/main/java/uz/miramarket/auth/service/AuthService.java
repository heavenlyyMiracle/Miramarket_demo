package uz.miramarket.auth.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import uz.miramarket.auth.api.LoginRequest;
import uz.miramarket.auth.api.LogoutRequest;
import uz.miramarket.auth.api.RegisterRequest;
import uz.miramarket.auth.api.TokenResponse;
import uz.miramarket.auth.exception.UserBlockedException;
import uz.miramarket.auth.exception.UsernameOrEmailTakenException;
import uz.miramarket.auth.repository.RefreshTokenRepository;
import uz.miramarket.security.jwt.JwtService;
import uz.miramarket.user.domain.Role;
import uz.miramarket.user.domain.Status;
import uz.miramarket.user.domain.User;
import uz.miramarket.user.repository.UserRepository;
import uz.miramarket.user.service.AvatarService;
import uz.miramarket.user.service.UserService;
import uz.miramarket.wallet.domain.Wallet;
import uz.miramarket.wallet.service.WalletService;

import java.math.BigDecimal;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final RefreshTokenRepository refreshTokenRepository;
    private final UserService userService;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final AvatarService avatarService;
    private final WalletService walletService;


    @Transactional
    public TokenResponse register(RegisterRequest registerRequest, MultipartFile avatar) {

        boolean existsByUsernameOrEmail = userRepository
                .existsByUsernameOrEmail(registerRequest.username(), registerRequest.email());

        if (existsByUsernameOrEmail) {
            throw new UsernameOrEmailTakenException("Username or email already exists");
        }

        User user = User.builder()
                .username(registerRequest.username())
                .email(registerRequest.email())
                .passwordHash(passwordEncoder.encode(registerRequest.password()))
                .build();


        if (avatar != null) {
            avatarService.replace(user, avatar);
        }

        userRepository.save(user);
        walletService.createWallet(user);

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

    @Transactional
    public void logoutAllDevices(String username) {
        tokenService.revokeAll(username);
    }
}