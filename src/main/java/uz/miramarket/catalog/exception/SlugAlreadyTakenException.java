package uz.miramarket.catalog.exception;

public class SlugAlreadyTakenException extends RuntimeException {
    public SlugAlreadyTakenException(String message) {
        super(message);
    }
}
