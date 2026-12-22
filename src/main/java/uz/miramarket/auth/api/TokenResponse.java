package uz.miramarket.auth.api;

public record TokenResponse(
        String accessToken,
        String refreshToken
) {
}
