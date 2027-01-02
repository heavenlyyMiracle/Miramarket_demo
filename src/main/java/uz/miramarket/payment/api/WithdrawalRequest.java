package uz.miramarket.payment.api;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record WithdrawalRequest(
        @NotNull
        @Min(10000)
        @Max(1000000)
        @Digits(integer = 7, fraction = 0)
        BigDecimal amount
) {
}
