package uz.miramarket.common.exception;

public class WithdrawalStatusConflictException extends RuntimeException {
    public WithdrawalStatusConflictException(String message) {
        super(message);
    }
}
