package uz.miramarket.security.oauth2.handler;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import uz.miramarket.security.oauth2.api.OAuth2RegistrationData;
import uz.miramarket.security.oauth2.enums.OAuth2Status;
import uz.miramarket.security.oauth2.service.OAuth2CodeService;
import uz.miramarket.security.oauth2.service.OAuth2Service;

import java.io.IOException;
import java.time.Duration;

@Component
public class OAuth2SuccessHandler implements AuthenticationSuccessHandler {

    private final OAuth2Service oAuth2Service;
    private final OAuth2CodeService oAuth2CodeService;

    public OAuth2SuccessHandler(OAuth2Service oAuth2Service, OAuth2CodeService oAuth2CodeService) {
        this.oAuth2Service = oAuth2Service;
        this.oAuth2CodeService = oAuth2CodeService;
    }

    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication
    ) throws IOException {

        if (!(authentication.getPrincipal() instanceof OidcUser user)) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        OAuth2Status status = oAuth2Service.authenticate(user);
        switch (status) {
            case REGISTRATION_REQUIRED -> {

                OAuth2RegistrationData data = new OAuth2RegistrationData(
                        user.getSubject(),
                        user.getEmail(),
                        user.getFullName(),
                        user.getPicture()
                );

                String code = oAuth2CodeService.generateCode(data);

                ResponseCookie cookie = ResponseCookie
                        .from("oauth2_registration", code)
                        .httpOnly(true)
                        .secure(false)
                        .sameSite("Lax")
                        .path("/api/auth/oauth2")
                        .maxAge(Duration.ofMinutes(5))
                        .build();

                response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());

                response.sendRedirect("http://localhost:5173/complete-registration");
            }

            case LOGIN -> {

                String code = oAuth2CodeService
                        .generateLoginCode(user.getSubject());

                ResponseCookie cookie = ResponseCookie
                        .from("oauth2_login", code)
                        .httpOnly(true)
                        .secure(false)
                        .sameSite("Lax")
                        .path("/api/auth/oauth2")
                        .maxAge(Duration.ofSeconds(60))
                        .build();

                response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());

                response.sendRedirect("http://localhost:5173/oauth2/callback");
            }

            case EMAIL_CONFLICT -> response.sendError(HttpServletResponse.SC_CONFLICT,
                    "Email already registered. Account linking requires verification.");
            case UNVERIFIED_EMAIL -> response.sendError(HttpServletResponse.SC_UNAUTHORIZED,
                    "Verified Google email required.");
        }
    }
}
