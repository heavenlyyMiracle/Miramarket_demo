package uz.miramarket.payment.api;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import uz.miramarket.payment.domain.PaymentProviderType;

import java.math.BigDecimal;

public record DepositRequest(

        @NotNull
        @Min(10000)
        @Max(999999)
        @Digits(integer = 6, fraction = 0)
        BigDecimal amount,

        @NotNull
        PaymentProviderType provider

) {}