package uz.miramarket.user.api;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import uz.miramarket.auth.service.AuthService;

@RestController
@RequestMapping("/api/user/security")
@RequiredArgsConstructor
public class UserSecurityController {

    private final AuthService authService;

    @PostMapping("/logout-all-devices")
    public ResponseEntity<Void> logoutAllDevices(Authentication authentication) {
        authService.logoutAllDevices(authentication.getName());
        return ResponseEntity.noContent().build();
    }
}
