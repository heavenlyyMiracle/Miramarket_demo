package uz.miramarket.miramarket.user.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import uz.miramarket.miramarket.user.service.AvatarService;
import org.springframework.core.io.Resource;
import uz.miramarket.miramarket.user.service.UserService;

@RestController
@RequestMapping("/api/avatars")
@RequiredArgsConstructor
public class AvatarController {


    private final AvatarService avatarService;
    private final UserService userService;

    @GetMapping(value = "/{id}", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<Resource> getAvatar(@PathVariable java.util.UUID id) {
        return ResponseEntity.ok(avatarService.getAvatar(id));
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
