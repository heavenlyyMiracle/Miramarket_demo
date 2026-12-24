package uz.miramarket.payment.api;


import java.math.BigDecimal;
import java.util.UUID;

public record PaymentRequest(


        UUID paymentId,

        BigDecimal amount,

        String currency
) {
}
