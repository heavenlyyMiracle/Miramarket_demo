package uz.miramarket.miramarket.chat.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import uz.miramarket.miramarket.chat.dto.MessageResponse;
import uz.miramarket.miramarket.chat.dto.SendMessageRequest;
import uz.miramarket.miramarket.chat.service.ChatService;
import uz.miramarket.miramarket.common.dto.PageResponse;

@RestController
@RequestMapping("/api/orders/{orderId}/messages")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    @GetMapping
    public ResponseEntity<PageResponse<MessageResponse>> getMessages(
            @PathVariable Long orderId,
            @RequestParam(required = false) Long afterId,
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                PageResponse.from(chatService.getMessages(orderId, afterId, PageRequest.of(page - 1, size), authentication))
        );
    }

    @PostMapping
    public ResponseEntity<MessageResponse> sendMessage(
            @PathVariable Long orderId,
            @Valid @RequestBody SendMessageRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                chatService.sendMessage(orderId, request, authentication)
        );
    }
}
