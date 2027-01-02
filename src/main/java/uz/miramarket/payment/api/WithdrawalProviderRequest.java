package uz.miramarket.payment.api;

import java.math.BigDecimal;
import java.util.UUID;

public record WithdrawalProviderRequest(


        UUID withdrawalId,
        BigDecimal amount,
        String currency

) {
}
