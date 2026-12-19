package uz.miramarket.miramarket.user.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import uz.miramarket.miramarket.user.dto.UserResponse;
import uz.miramarket.miramarket.user.service.UserService;

@RestController
@RequestMapping("/api/user/me")
@RequiredArgsConstructor
public class UserController {


    private final UserService userService;


    @GetMapping
    public ResponseEntity<UserResponse> profile(Authentication authentication) {

        UserResponse userProfile = userService.getProfile(authentication);

        return ResponseEntity.ok(userProfile);
    }

    @PostMapping("/upload-avatar")
    public ResponseEntity<Void> upload(@AuthenticationPrincipal String username,
                         @RequestParam("file") MultipartFile file) {

        userService.changeAvatar(username, file);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/avatar")
    public ResponseEntity<Void> deleteAvatar(@AuthenticationPrincipal String username) {
        userService.changeAvatar(username, null);
        return ResponseEntity.noContent().build();
    }
}
