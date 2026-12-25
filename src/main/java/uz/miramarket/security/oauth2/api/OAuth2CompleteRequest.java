package uz.miramarket.security.oauth2.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record OAuth2CompleteRequest(

        @NotBlank
        @Size(min = 3, max = 50)
        String username

) {}