package uz.miramarket.auth.api;

import uz.miramarket.auth.enums.AuthStatus;

public record EmailVerifyResponse(
        AuthStatus status,
        TokenResponse tokens
) {}
