package uz.miramarket.listing.api;

import java.math.BigDecimal;

public record FeedItem(
        Long id, String title, String slug, BigDecimal price, String image,
        String gameName, String gameSlug, String gameImage, String categorySlug,
        String sellerUsername, String sellerAvatar, Double rating
) {}
