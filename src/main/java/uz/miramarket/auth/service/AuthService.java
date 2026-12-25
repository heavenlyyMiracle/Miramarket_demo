package uz.miramarket.auth.service;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import uz.miramarket.auth.api.EmailAuthResult;
import uz.miramarket.auth.api.LogoutRequest;
import uz.miramarket.auth.api.OtpVerifyRequest;
import uz.miramarket.auth.api.TokenResponse;
import uz.miramarket.auth.enums.AuthStatus;
import uz.miramarket.auth.exception.InvalidTokenException;
import uz.miramarket.auth.exception.UsernameOrEmailTakenException;
import uz.miramarket.auth.repository.RefreshTokenRepository;
import uz.miramarket.security.oauth2.api.OAuth2CompleteRequest;
import uz.miramarket.security.oauth2.api.OAuth2RegistrationData;
import uz.miramarket.security.oauth2.service.OAuth2CodeService;
import uz.miramarket.user.domain.User;
import uz.miramarket.user.repository.UserRepository;
import uz.miramarket.user.service.AvatarService;
import uz.miramarket.wallet.service.WalletService;

import java.sql.SQLException;
import java.util.Locale;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final UserRepository userRepository;
    private final TokenService tokenService;
    private final AvatarService avatarService;
    private final WalletService walletService;
    private final OAuth2CodeService oAuth2CodeService;
    private final OtpService otpService;

    @Transactional
    public TokenResponse completeRegistration(
            String code,
            OAuth2CompleteRequest request,
            MultipartFile avatar
    ) {
        OAuth2RegistrationData data =
                oAuth2CodeService.reserveRegistration(code);

        if (data.googleId() != null &&
                userRepository.findByGoogleId(data.googleId()).isPresent()) {
            throw new InvalidTokenException();
        }

        if (userRepository.existsByUsernameOrEmailIgnoreCase(
                request.username(), data.email())) {

            throw new UsernameOrEmailTakenException(
                    "Username or email already exists"
            );
        }

        return createAccount(request.username(), data.email(), data.googleId(), avatar);
    }

    @Transactional
    public EmailAuthResult verifyEmail(OtpVerifyRequest request) {

        String email = request.email()
                .trim()
                .toLowerCase(Locale.ROOT);

        otpService.verifyOtp(email, request.code());

        Optional<User> optional = userRepository
                .findByEmailIgnoreCase(email);

        if (optional.isPresent()) {

            User user = optional.get();

            TokenResponse tokens = tokenService.issueTokens(user);

            return new EmailAuthResult(
                    AuthStatus.LOGIN,
                    tokens,
                    null
            );
        }

        OAuth2RegistrationData data = new OAuth2RegistrationData(
                null,
                email,
                null,
                null
        );

        String code = oAuth2CodeService.generateCode(data);

        return new EmailAuthResult(
                AuthStatus.REGISTRATION_REQUIRED,
                null,
                code
        );
    }


    private TokenResponse createAccount(String username, String email, String googleId, MultipartFile avatar) {

        User user = User.builder()
                .username(username)
                .email(email.toLowerCase(Locale.ROOT))
                .googleId(googleId)
                .build();

        if (avatar != null && !avatar.isEmpty()) {
            avatarService.replace(user, avatar);
        }

        try {
            userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException ex) {
            if (ex.getMostSpecificCause() instanceof SQLException sql && "23505".equals(sql.getSQLState())) {
                throw new UsernameOrEmailTakenException("Account already exists");
            }
            throw ex;
        }
        walletService.createWallet(user);

        return tokenService.issueTokens(user);
    }

    @Transactional
    public TokenResponse oauth2Login(String code) {

        String googleId = oAuth2CodeService.consumeLoginCode(code);

        User user = userRepository.findByGoogleId(googleId)
                .orElseThrow(() ->
                        new InvalidTokenException("User not found"));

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
