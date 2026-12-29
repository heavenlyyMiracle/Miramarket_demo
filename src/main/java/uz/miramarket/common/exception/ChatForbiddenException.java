package uz.miramarket.common.exception;

public class ChatForbiddenException extends RuntimeException {
    public ChatForbiddenException(String message) {
        super(message);
    }
}
