package uz.miramarket.miramarket.auth.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import uz.miramarket.miramarket.auth.dto.LoginRequest;
import uz.miramarket.miramarket.auth.dto.LogoutRequest;
import uz.miramarket.miramarket.auth.dto.RefreshRequest;
import uz.miramarket.miramarket.auth.dto.TokenResponse;
import uz.miramarket.miramarket.auth.service.AuthService;
import uz.miramarket.miramarket.auth.service.TokenService;
import uz.miramarket.miramarket.user.dto.RegisterRequest;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {


    private final AuthService authService;
    private final TokenService tokenService;


    @PostMapping("/login")
    public ResponseEntity<TokenResponse> login( @Valid @RequestBody LoginRequest loginRequest){

        TokenResponse login = authService.login(loginRequest);

        return ResponseEntity.ok(login);
    }

    @PostMapping("/register")
    public ResponseEntity<TokenResponse> register( @Valid @RequestBody RegisterRequest registerRequest){

        TokenResponse tokens = authService.register(registerRequest);

        return ResponseEntity.ok(tokens);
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

    @PostMapping("/logout-all-devices")
    public ResponseEntity<Void> logoutAllDevices(@Valid @RequestBody LogoutRequest request) {
        authService.logoutAllDevices(request);
        return ResponseEntity.noContent().build();
    }


}
