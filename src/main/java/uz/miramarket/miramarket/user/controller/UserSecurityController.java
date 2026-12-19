package uz.miramarket.miramarket.user.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import uz.miramarket.miramarket.auth.service.AuthService;
import uz.miramarket.miramarket.user.dto.EmailChangeRequest;
import uz.miramarket.miramarket.user.dto.PasswordChangeRequest;
import uz.miramarket.miramarket.user.service.UserService;

@RestController
@RequestMapping("/api/user/security")
@RequiredArgsConstructor
public class UserSecurityController {


    private final UserService userService;
    private final AuthService authService;


    @PostMapping("/logout-all-devices")
    public ResponseEntity<Void> logoutAllDevices(Authentication authentication) {
        authService.logoutAllDevices(authentication.getName());
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/change-password")
    public ResponseEntity<Void> changePassword(@Valid @RequestBody PasswordChangeRequest passwordChangeRequest, Authentication authentication) {

        userService.changePassword(passwordChangeRequest, authentication);

        return ResponseEntity.accepted().build();
    }

    @PatchMapping("/change-email")
    public ResponseEntity<Void> changeEmail(@Valid @RequestBody EmailChangeRequest emailChangeRequest, Authentication authentication) {
        userService.changeEmail(emailChangeRequest, authentication);
        return ResponseEntity.accepted().build();
    }





}
