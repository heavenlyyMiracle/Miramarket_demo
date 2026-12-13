package uz.miramarket.miramarket.jwt;

public record TokenResponse(
        String accessToken,
        String refreshToken
) {
}
