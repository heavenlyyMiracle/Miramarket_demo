package uz.miramarket.common.exception;

public class OrderCreationConflictException extends RuntimeException {
    public OrderCreationConflictException(String message) {
        super(message);
    }
}
