package uz.miramarket.listing.api;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import uz.miramarket.listing.domain.ListingStatus;

public record ListingResponse(
        Long id,
        String sellerId,
        String sellerUsername,
        Long categoryId,
        String gameSlug,
        String categorySlug,
        String title,
        String slug,
        String description,
        BigDecimal price,
        int quantity,
        List<String> images,
        ListingStatus status,
        Instant createdAt
) {}
