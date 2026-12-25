package uz.miramarket.security.oauth2.api;

public record OAuth2RegistrationData(
        String googleId,
        String email,
        String name,
        String avatar
) {}