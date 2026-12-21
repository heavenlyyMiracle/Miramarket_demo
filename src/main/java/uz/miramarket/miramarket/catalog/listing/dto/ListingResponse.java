package uz.miramarket.miramarket.catalog.listing.dto;

import java.math.BigInteger;
import java.time.Instant;
import java.util.List;
import uz.miramarket.miramarket.catalog.listing.enums.ListingStatus;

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
        BigInteger price,
        int quantity,
        List<String> images,
        ListingStatus status,
        Instant createdAt
) {}
