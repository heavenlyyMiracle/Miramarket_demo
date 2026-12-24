package uz.miramarket.payment.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.miramarket.payment.api.PaymentResponse;
import uz.miramarket.payment.domain.Payment;
import uz.miramarket.payment.domain.PaymentStatus;
import uz.miramarket.payment.domain.PaymentProviderType;
import uz.miramarket.payment.exception.PaymentNotFoundException;
import uz.miramarket.payment.repository.PaymentRepository;
import uz.miramarket.wallet.domain.Wallet;

import java.math.BigDecimal;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PaymentTransactionService {


    private final PaymentRepository paymentRepository;

    @Transactional
    public Payment createPendingPayment(
            Wallet wallet,
            BigDecimal amount,
            PaymentProviderType providerType,
            String currency,
            UUID idempotencyKey
            ){

        Payment payment = Payment.builder()
                .wallet(wallet)
                .amount(amount)
                .currency(currency)
                .provider(providerType)
                .status(PaymentStatus.PENDING)
                .idempotencyKey(idempotencyKey)
                .build();

        return paymentRepository.save(payment);
    }


    @Transactional
    public void saveProviderResponse(
            UUID paymentId,
            PaymentResponse response
    ) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() ->
                        new PaymentNotFoundException("Payment not found")
                );

        payment.setExternalPaymentId(response.externalPaymentId());
        payment.setPaymentUrl(response.paymentUrl());
    }








}
