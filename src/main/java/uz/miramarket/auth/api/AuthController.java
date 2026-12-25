package uz.miramarket.auth.api;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import uz.miramarket.security.oauth2.handler.OAuth2Cookies;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import uz.miramarket.auth.service.AuthService;
import uz.miramarket.auth.service.TokenService;
import uz.miramarket.security.oauth2.api.OAuth2CompleteRequest;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final OAuth2Cookies cookies;
    private final AuthService authService;
    private final TokenService tokenService;

    @PostMapping("/refresh")
    public ResponseEntity<TokenResponse> refresh(@Valid @RequestBody RefreshRequest refreshRequest) {
        return ResponseEntity.ok(tokenService.refresh(refreshRequest));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@Valid @RequestBody LogoutRequest request) {
        authService.logout(request);
        return ResponseEntity.noContent().build();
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
