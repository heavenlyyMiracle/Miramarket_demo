package uz.miramarket.auth.exception;

public class RefreshTokenReuseException
        extends InvalidTokenException {

    public RefreshTokenReuseException() {
        super("Refresh token already used");
    }
}