package uz.miramarket.auth.exception;

public class UsernameOrEmailTakenException extends RuntimeException {
    public UsernameOrEmailTakenException(String message) {
        super(message);
    }
}
