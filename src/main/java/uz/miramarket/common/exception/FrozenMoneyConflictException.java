package uz.miramarket.common.exception;

public class FrozenMoneyConflictException extends RuntimeException {
    public FrozenMoneyConflictException(String message) {
        super(message);
    }
}
