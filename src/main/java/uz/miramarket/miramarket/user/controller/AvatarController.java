package uz.miramarket.miramarket.user.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import uz.miramarket.miramarket.user.service.AvatarService;
import org.springframework.core.io.Resource;

@RestController
@RequestMapping("/api/avatars")
@RequiredArgsConstructor
public class AvatarController {


    private final AvatarService avatarService;

    @GetMapping(value = "/{id}", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<Resource> getAvatar(@PathVariable java.util.UUID id) {
        return ResponseEntity.ok(avatarService.getAvatar(id));
    }



}
