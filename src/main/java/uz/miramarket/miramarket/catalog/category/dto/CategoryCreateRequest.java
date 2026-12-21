package uz.miramarket.miramarket.catalog.category.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CategoryCreateRequest(
        @NotNull(message = "REQUIRED") Long gameId,
        @NotBlank(message = "REQUIRED") @Size(min = 2, max = 100) String name,
        @NotBlank(message = "REQUIRED") @Size(max = 100)
        @Pattern(regexp = "^[a-z0-9]+(-[a-z0-9]+)*$") String slug,
        int sortOrder
) {}
