package uz.miramarket.chat.api;

import uz.miramarket.chat.domain.MessageType;

import java.time.Instant;

public record MessageResponse(
        Long id,
        Long orderId,
        String senderId,
        String senderUsername,
        MessageType type,
        String text,
        Instant createdAt
) {}
