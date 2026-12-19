package uz.miramarket.miramarket.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EmailChangeRequest(
        @NotBlank(message = "REQUIRED")
        @Email(message = "INVALID_EMAIL")
        String newEmail,

        @NotBlank(message = "REQUIRED")
        @Size(min = 8, max = 72, message = "INVALID_LENGTH")
        String password
) {
}
