package uz.miramarket.miramarket.auth.dto;

public record TokenResponse(
        String accessToken,
        String refreshToken
) {
}
