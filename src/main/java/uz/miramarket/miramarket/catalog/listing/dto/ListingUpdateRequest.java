package uz.miramarket.miramarket.catalog.listing.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigInteger;

public record ListingUpdateRequest(
        @Size(min = 3, max = 150) @Pattern(regexp = "(?s).*\\S.*") String title,
        @Size(min = 100, max = 5000) @Pattern(regexp = "(?s).*\\S.*") String description,
        @Min(5000) @Max(100000000) BigInteger price,
        @PositiveOrZero Integer quantity
) {}
