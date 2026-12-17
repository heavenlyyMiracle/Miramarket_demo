package uz.miramarket.miramarket.security.jwt;

public record TokenData(
        String username,
        String role,
        String type
) {
}
