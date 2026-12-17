package uz.miramarket.miramarket.auth.dto;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank(message = "REQUIRED")
        String username,

        @NotBlank(message = "REQUIRED")
        String password
) {}