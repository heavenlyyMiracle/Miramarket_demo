package uz.miramarket.review.api;

import jakarta.validation.constraints.*;

public record CreateReviewRequest(
        @NotNull @Min(1) @Max(5) Integer rating,
        @Size(max = 300) String text
) {}
