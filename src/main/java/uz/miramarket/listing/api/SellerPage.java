package uz.miramarket.listing.api;

import uz.miramarket.common.api.PageResponse;

import java.time.Instant;

public record SellerPage(String sellerId, String username, String avatar, Instant createdAt,
                         PageResponse<ListingResponse> listings) {}
