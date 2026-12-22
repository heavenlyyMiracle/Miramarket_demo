package uz.miramarket.listing.api;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record ListingUpdateRequest(
        @NotBlank @Size(min = 3, max = 150) String title,
        @NotBlank @Size(min = 100, max = 5000) String description,
        @NotNull @Min(5000) @Max(100000000) @Digits(integer = 9, fraction = 2) BigDecimal price,
        @NotNull @PositiveOrZero Integer quantity
) {
    public ListingUpdateRequest {
        if (title != null) title = title.strip();
        if (description != null) description = description.strip();
    }
}
