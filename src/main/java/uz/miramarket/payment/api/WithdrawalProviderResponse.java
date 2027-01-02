package uz.miramarket.payment.api;

import uz.miramarket.payment.domain.WithdrawalStatus;

public record WithdrawalProviderResponse(

        String externalWithdrawalId,
        WithdrawalStatus status,
        String failureReason

) {
}
