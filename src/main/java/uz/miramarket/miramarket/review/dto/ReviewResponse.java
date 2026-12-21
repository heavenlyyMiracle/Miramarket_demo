package uz.miramarket.miramarket.review.dto;

import java.time.Instant;

public record ReviewResponse(
        Long id,
        String authorId,
        String authorUsername,
        String sellerId,
        int rating,
        String text,
        Instant createdAt
) {}
