package uz.miramarket.common.exception;

public class WithdrawalNotFoundException extends RuntimeException {
    public WithdrawalNotFoundException(String message) {
        super(message);
    }
}
