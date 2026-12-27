package uz.miramarket.common.exception;

public class FrozenMoneyNotFoundException extends RuntimeException {
    public FrozenMoneyNotFoundException(String message) {
        super(message);
    }
}
