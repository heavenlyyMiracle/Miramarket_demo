package uz.miramarket.miramarket.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import uz.miramarket.miramarket.user.Language;

public record RegisterRequest(

        @NotBlank(message = "REQUIRED")
        @Size(min = 3, max = 50, message = "INVALID_LENGTH")
        String username,

        @NotBlank(message = "REQUIRED")
        @Email(message = "INVALID_EMAIL")
        String email,

        @NotBlank(message = "REQUIRED")
        @Size(min = 8, max = 72, message = "INVALID_LENGTH")
        String password,

        @NotNull(message = "REQUIRED")
        Language language
) {}