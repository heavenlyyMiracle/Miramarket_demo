package uz.miramarket.review.api;

import java.math.BigDecimal;
import java.time.Instant;

public record ReviewResponse(
        Long id,
        String authorId,
        String authorUsername,
        String sellerId,
        int rating,
        String text,
        Instant createdAt,
        String authorAvatar,
        Product product
) {
    public record Product(Long id, String title, BigDecimal price, String slug, String gameSlug, String categorySlug) {}
}
