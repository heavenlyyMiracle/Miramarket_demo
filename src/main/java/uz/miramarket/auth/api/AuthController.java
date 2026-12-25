package uz.miramarket.auth.api;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import uz.miramarket.auth.enums.AuthStatus;
import uz.miramarket.auth.service.AuthService;
import uz.miramarket.auth.service.OtpService;
import uz.miramarket.auth.service.TokenService;
import uz.miramarket.security.config.OAuth2Properties;
import uz.miramarket.security.oauth2.api.OAuth2CompleteRequest;
import uz.miramarket.security.oauth2.handler.OAuth2Cookies;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final OAuth2Cookies cookies;
    private final AuthService authService;
    private final TokenService tokenService;
    private final OtpService otpService;
    private final OAuth2Properties properties;

    @PostMapping("/refresh")
    public ResponseEntity<TokenResponse> refresh(@Valid @RequestBody RefreshRequest refreshRequest) {
        return ResponseEntity.ok(tokenService.refresh(refreshRequest));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@Valid @RequestBody LogoutRequest request) {
        authService.logout(request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/email/send")
    public ResponseEntity<Void> sendOtp(
            @Valid @RequestBody EmailRequest request
    ) {
        otpService.sendOtp(request.email());
        return ResponseEntity.accepted().build();
    }

    @PostMapping("/email/verify")
    public ResponseEntity<EmailVerifyResponse> verifyEmail(
            @Valid @RequestBody OtpVerifyRequest request
    ) {
        EmailAuthResult result = authService.verifyEmail(request);

        EmailVerifyResponse response = new EmailVerifyResponse(
                result.status(),
                result.tokens()
        );

        if (result.status() == AuthStatus.REGISTRATION_REQUIRED) {

            String cookie = cookies.create(
                    OAuth2Cookies.REGISTRATION,
                    result.registrationCode(),
                    properties.oauth2().registrationTtl()
            );

            return ResponseEntity.ok()
                    .header(HttpHeaders.SET_COOKIE, cookie)
                    .body(response);
        }

        return ResponseEntity.ok(response);
    }


    @PostMapping(
            value = "/oauth2/complete-registration",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<TokenResponse> completeRegistration(
            @CookieValue(required = false, value = OAuth2Cookies.REGISTRATION) String code,
            @RequestPart("user") @Valid OAuth2CompleteRequest request,
            @RequestPart(value = "avatar", required = false)
            MultipartFile avatar
    ) {
        return clearCookie(OAuth2Cookies.REGISTRATION, authService.completeRegistration(code, request, avatar));
    }

    @PostMapping("/oauth2/login")
    public ResponseEntity<TokenResponse> oauth2Login(
            @CookieValue(required = false, value = OAuth2Cookies.LOGIN) String code
    ) {
        return clearCookie(OAuth2Cookies.LOGIN, authService.oauth2Login(code));
    }

    private ResponseEntity<TokenResponse> clearCookie(String name, TokenResponse tokens) {
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookies.clear(name))
                .body(tokens);
    }
}
