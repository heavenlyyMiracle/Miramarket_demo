package uz.miramarket.auth.api;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseCookie;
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
            @CookieValue("oauth2_registration") String code,
            @RequestPart("user") @Valid OAuth2CompleteRequest request,
            @RequestPart(value = "avatar", required = false)
            MultipartFile avatar
    ) {
        return clearCookie("oauth2_registration", authService.completeRegistration(code, request, avatar));
    }

    @PostMapping("/oauth2/login")
    public ResponseEntity<TokenResponse> oauth2Login(
            @CookieValue("oauth2_login") String code,
            @RequestHeader("X-OAuth-Request") String header
    ) {
        return clearCookie("oauth2_login", authService.oauth2Login(code));
    }

    private ResponseEntity<TokenResponse> clearCookie(String name, TokenResponse tokens) {
        ResponseCookie cookie = ResponseCookie.from(name, "")
                .httpOnly(true)
                .path("/api/auth/oauth2")
                .maxAge(0)
                .build();

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(tokens);
    }
}
