package uz.miramarket.wallet.api;

import java.math.BigDecimal;

public record WalletResponse(


        BigDecimal balance,

        BigDecimal frozenBalance

) {
}
