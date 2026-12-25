package uz.miramarket.auth.api;

import uz.miramarket.auth.enums.AuthStatus;

public record EmailAuthResult(
        AuthStatus status,
        TokenResponse tokens,
        String registrationCode
) {}
