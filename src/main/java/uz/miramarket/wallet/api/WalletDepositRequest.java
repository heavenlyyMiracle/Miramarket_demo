package uz.miramarket.wallet.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record WalletDepositRequest(


        @NotNull
        @Min(10000)
        @Max(100000000)
        BigDecimal amount,

        @NotBlank
        String username


) {
}
