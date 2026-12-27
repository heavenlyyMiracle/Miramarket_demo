package uz.miramarket.common.exception;

public class ChatCreationConflictException extends RuntimeException {
    public ChatCreationConflictException(String message) {
        super(message);
    }

    public ChatCreationConflictException(String message, Throwable cause) {
        super(message, cause);
    }


}
