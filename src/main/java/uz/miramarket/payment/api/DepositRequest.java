package uz.miramarket.payment.api;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import uz.miramarket.payment.enums.Currency;
import uz.miramarket.payment.domain.PaymentProviderType;

import java.math.BigDecimal;

public record DepositRequest(

        @NotNull
        @Min(1)
        @Max(10000)
        @Digits(integer = 5, fraction = 2)
        BigDecimal amount,

        @NotNull
        PaymentProviderType provider,

        @NotNull
        Currency currency

) {}