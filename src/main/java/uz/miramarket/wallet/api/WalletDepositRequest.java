package uz.miramarket.wallet.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import java.math.BigDecimal;

public record WalletDepositRequest(


        @Min(10000)
        @Max(100000000)
        BigDecimal amount,

        @NotBlank
        String username


) {
}
