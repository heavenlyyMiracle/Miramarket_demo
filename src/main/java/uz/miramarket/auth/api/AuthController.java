package uz.miramarket.auth.api;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import uz.miramarket.auth.service.AuthService;
import uz.miramarket.auth.service.TokenService;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {


    private final AuthService authService;
    private final TokenService tokenService;


    @PostMapping("/login")
    public ResponseEntity<TokenResponse> loginByUsername( @Valid @RequestBody LoginRequest loginRequest){

        TokenResponse login = authService.login(loginRequest);

        return ResponseEntity.ok(login);
    }

    @PostMapping(
            value = "/register",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<TokenResponse> register(
            @RequestPart("user") @Valid RegisterRequest request,
            @RequestPart(value = "avatar", required = false)
            MultipartFile avatar
    ) {
        return  ResponseEntity.ok(authService.register(request, avatar));
    }

    @PostMapping("/refresh")
    public ResponseEntity<TokenResponse> refresh(@Valid @RequestBody RefreshRequest refreshRequest){
        return ResponseEntity.ok(tokenService.refresh(refreshRequest));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@Valid @RequestBody LogoutRequest request) {
        authService.logout(request);
        return ResponseEntity.noContent().build();
    }


}
