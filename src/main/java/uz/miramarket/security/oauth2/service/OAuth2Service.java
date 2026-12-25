package uz.miramarket.security.oauth2.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.miramarket.security.oauth2.enums.OAuth2Status;
import uz.miramarket.user.repository.UserRepository;

@Service
@RequiredArgsConstructor
public class OAuth2Service {

    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public OAuth2Status authenticate(OidcUser user) {

        String googleId = user.getSubject();
        String email = user.getEmail();

        if (!Boolean.TRUE.equals(user.getEmailVerified()) || email == null || email.isBlank()
                || googleId == null || googleId.isBlank()) {
            return OAuth2Status.UNVERIFIED_EMAIL;
        }

        if (userRepository.findByGoogleId(googleId).isPresent()) {
            return OAuth2Status.LOGIN;
        }

        if (userRepository.existsByEmailIgnoreCase(email)) {
            return OAuth2Status.EMAIL_CONFLICT;
        }

        return OAuth2Status.REGISTRATION_REQUIRED;
    }
}