package uz.miramarket.payment.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.miramarket.payment.domain.Payment;
import uz.miramarket.payment.domain.PaymentProviderType;
import uz.miramarket.payment.domain.PaymentStatus;
import uz.miramarket.payment.enums.Currency;
import uz.miramarket.payment.exception.PaymentConflictException;
import uz.miramarket.payment.exception.PaymentNotFoundException;
import uz.miramarket.payment.repository.PaymentRepository;
import uz.miramarket.wallet.service.WalletService;

import java.math.BigDecimal;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class PaymentCompletionService {

    private final PaymentRepository paymentRepository;
    private final WalletService walletService;

    @Transactional
    public void complete(
            PaymentProviderType provider,
            String externalPaymentId,
            BigDecimal amount,
            String currency) {
        Payment payment = paymentRepository
                .findByProviderAndExternalPaymentId(
                        provider, externalPaymentId
                )
                .orElseThrow(() ->
                        new PaymentNotFoundException("Payment not found")
                );

        if (payment.getAmount().compareTo(amount) != 0
                || !payment.getCurrency().equalsIgnoreCase(currency)
                || !Currency.UZS.name().equalsIgnoreCase(currency)) {

            throw new PaymentConflictException(
                    "Payment amount or currency mismatch"
            );
        }

        Long walletId = payment.getWallet().getId();

        int updated = paymentRepository.updatePaymentStatus(
                payment.getId(),
                PaymentStatus.PENDING,
                PaymentStatus.SUCCESS,
                Instant.now()
        );

        if (updated == 0) {
            return;
        }

        walletService.deposit(walletId, payment.getAmount());
    }
}