package uz.miramarket.catalog.category.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CategoryUpdateRequest(
        @NotBlank(message = "REQUIRED") @Size(min = 2, max = 100) String name,
        int sortOrder
) {}
