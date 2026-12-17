package uz.miramarket.miramarket.catalog.category.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CategoryRequest(
        @NotNull(message = "REQUIRED") Long gameId,
        @NotBlank(message = "REQUIRED") String name,
        @NotBlank(message = "REQUIRED") String slug,
        int sortOrder
) {}
