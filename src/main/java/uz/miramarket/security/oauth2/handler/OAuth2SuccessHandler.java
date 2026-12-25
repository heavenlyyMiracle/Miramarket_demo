package uz.miramarket.security.oauth2.handler;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import tools.jackson.databind.ObjectMapper;
import uz.miramarket.common.exception.ErrorResponseDTO;
import uz.miramarket.security.config.OAuth2Properties;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import uz.miramarket.security.oauth2.api.OAuth2RegistrationData;
import uz.miramarket.security.oauth2.enums.OAuth2Status;
import uz.miramarket.security.oauth2.service.OAuth2CodeService;
import uz.miramarket.security.oauth2.service.OAuth2Service;

import java.io.IOException;


@Component
@RequiredArgsConstructor
public class OAuth2SuccessHandler implements AuthenticationSuccessHandler {

    private final OAuth2Service oAuth2Service;
    private final OAuth2CodeService oAuth2CodeService;

    private final OAuth2Properties properties;
    private final OAuth2Cookies cookies;
    private final ObjectMapper mapper;

    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication
    ) throws IOException {

        if (!(authentication.getPrincipal() instanceof OidcUser user)) {
            error(request, response, 401, "OIDC identity required");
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

                response.addHeader(HttpHeaders.SET_COOKIE, cookies.create(
                        OAuth2Cookies.REGISTRATION, code, properties.oauth2().registrationTtl()));
                response.sendRedirect(properties.frontendUrl() + "/complete-registration");
            }
            case LOGIN -> {
                String code = oAuth2CodeService.generateLoginCode(user.getSubject());
                response.addHeader(HttpHeaders.SET_COOKIE, cookies.create(
                        OAuth2Cookies.LOGIN, code, properties.oauth2().loginTtl()));
                response.sendRedirect(properties.frontendUrl() + "/oauth2/callback");
            }
            case EMAIL_CONFLICT -> error(request, response, 409, "Email already registered");
            case UNVERIFIED_EMAIL -> error(request, response, 401, "Verified Google email required");
        }
    }

    private void error(HttpServletRequest request, HttpServletResponse response, int status, String message)
            throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        mapper.writeValue(response.getWriter(), new ErrorResponseDTO(status, message, request.getRequestURI()));
    }
}
