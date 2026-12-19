package uz.miramarket.miramarket.common.exception.exceptions;

public class RefreshTokenReuseException
        extends InvalidTokenException {

    public RefreshTokenReuseException() {
        super("Refresh token already used");
    }
}