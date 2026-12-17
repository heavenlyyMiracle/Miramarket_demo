package uz.miramarket.miramarket.common.exception.exceptions;

public class SlugAlreadyTakenException extends RuntimeException {
    public SlugAlreadyTakenException(String message) {
        super(message);
    }
}
