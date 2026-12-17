package uz.miramarket.miramarket.catalog.game.dto;

import jakarta.validation.constraints.NotBlank;

public record GameRequest(
        @NotBlank(message = "REQUIRED") String name,
        @NotBlank(message = "REQUIRED") String slug
) {}
