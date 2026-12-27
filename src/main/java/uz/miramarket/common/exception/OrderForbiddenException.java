package uz.miramarket.common.exception;

public class OrderForbiddenException extends RuntimeException {
    public OrderForbiddenException(String message) {
        super(message);
    }
}
