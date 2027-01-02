package uz.miramarket.payment.api;

import uz.miramarket.payment.domain.WithdrawalStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record WithdrawalResponse(

        UUID id,

        BigDecimal amount,

        String currency,

        WithdrawalStatus status,

        Instant createdAt,

        Instant processedAt
) {
}
