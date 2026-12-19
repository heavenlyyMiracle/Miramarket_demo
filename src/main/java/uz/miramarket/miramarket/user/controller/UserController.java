package uz.miramarket.miramarket.user.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import uz.miramarket.miramarket.user.dto.PasswordChangeRequest;
import uz.miramarket.miramarket.user.dto.UserResponse;
import uz.miramarket.miramarket.user.entity.User;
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







}
