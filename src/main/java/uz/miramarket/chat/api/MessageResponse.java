package uz.miramarket.chat.api;

import java.time.Instant;

public record MessageResponse(
        Long id,
        Long orderId,
        String senderId,
        String senderUsername,
        String text,
        Instant createdAt
) {}
