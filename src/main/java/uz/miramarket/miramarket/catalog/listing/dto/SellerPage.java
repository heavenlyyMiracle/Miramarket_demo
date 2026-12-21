package uz.miramarket.miramarket.catalog.listing.dto;

import uz.miramarket.miramarket.common.dto.PageResponse;

import java.time.Instant;

public record SellerPage(String username, String avatar, Instant createdAt,
                         PageResponse<ListingResponse> listings) {}
