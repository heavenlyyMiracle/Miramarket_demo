package uz.miramarket.miramarket.catalog.game.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record GameRequest(
        @NotBlank(message = "REQUIRED") @Size(min = 2, max = 100) String name,
        @NotBlank(message = "REQUIRED") @Size(max = 100)
        @Pattern(regexp = "^[a-z0-9]+(-[a-z0-9]+)*$") String slug
) {}
