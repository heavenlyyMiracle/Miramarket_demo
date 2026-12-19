package uz.miramarket.miramarket.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PasswordChangeRequest(

        @NotBlank(message = "REQUIRED")
        @Size(min = 8, max = 72, message = "INVALID_LENGTH")
        String oldPassword,


        @NotBlank(message = "REQUIRED")
        @Size(min = 8, max = 72, message = "INVALID_LENGTH")
        String newPassword



) {
}
