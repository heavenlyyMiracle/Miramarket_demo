package uz.miramarket.miramarket.common.exception.exceptions;

public class UsernameOrEmailTakenException extends RuntimeException {
    public UsernameOrEmailTakenException(String message) {
        super(message);
    }
}
