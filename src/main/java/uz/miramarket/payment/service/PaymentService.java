package uz.miramarket.payment.service;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import uz.miramarket.payment.api.DepositRequest;
import uz.miramarket.payment.api.PaymentRequest;
import uz.miramarket.payment.api.PaymentResponse;
import uz.miramarket.payment.domain.Payment;
import uz.miramarket.payment.domain.PaymentProviderType;
import uz.miramarket.payment.domain.PaymentStatus;
import uz.miramarket.payment.enums.Currency;
import uz.miramarket.payment.exception.IdempotencyConflictException;
import uz.miramarket.payment.exception.PaymentConflictException;
import uz.miramarket.payment.exception.PaymentNotFoundException;
import uz.miramarket.payment.interfaces.PaymentProvider;
import uz.miramarket.payment.provider.PaymentProviderRegistry;
import uz.miramarket.payment.repository.PaymentRepository;
import uz.miramarket.wallet.domain.Wallet;
import org.hibernate.exception.ConstraintViolationException;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentProviderRegistry registry;
    private final PaymentTransactionService transactionService;
    private final PaymentRepository paymentRepository;

    public Payment getById(UUID id) {
        return paymentRepository.findById(id).orElseThrow( () -> new PaymentNotFoundException("Payment with id " + id + " not found.") );
    }


    public PaymentResponse deposit(
            Wallet wallet,
            DepositRequest depositRequest,
            UUID idempotencyKey
    ) {


        Optional<Payment> existingPayment =
                paymentRepository.findByWalletAndIdempotencyKey(
                        wallet, idempotencyKey
                );

        if (existingPayment.isPresent()) {
            return handleExistingPayment(existingPayment.get(), depositRequest);
        }

        PaymentProvider provider = registry.getProvider(depositRequest.provider());

        Payment payment;

        try {
            payment = transactionService.createPendingPayment(
                    wallet,
                    depositRequest.amount(),
                    depositRequest.provider(),
                    Currency.UZS.name(),
                    idempotencyKey);

        }catch (DataIntegrityViolationException e) {

            if (!isIdempotencyConflict(e)) {
                throw e;
            }

            Payment existing = paymentRepository.findByWalletAndIdempotencyKey(wallet, idempotencyKey).orElseThrow(() -> e);

            return handleExistingPayment(existing, depositRequest);
        }


        PaymentRequest request = new PaymentRequest(
                payment.getId(),
                payment.getAmount(),
                payment.getCurrency()
        );

        PaymentResponse response = provider.createPayment(request);

        transactionService.saveProviderResponse(
                payment.getId(), response
        );

        return response;
    }


    public void recoverPayment(UUID paymentId) {

        Payment payment = getById(paymentId);

        if (payment.getStatus() != PaymentStatus.PENDING) return;
        if (payment.getPaymentUrl() != null || payment.getExternalPaymentId() != null) return;

        PaymentRequest request = new PaymentRequest(
                payment.getId(),
                payment.getAmount(),
                payment.getCurrency()
        );
        PaymentProvider provider = registry.getProvider(payment.getProvider());

        boolean canRetry = transactionService.tryStartRecovery(paymentId);

        if (!canRetry) {
            return;
        }

        PaymentResponse paymentResponse = provider.createPayment(request);

        transactionService.saveProviderResponse(paymentId, paymentResponse);


    }



    private PaymentResponse handleExistingPayment(
            Payment payment,
            DepositRequest depositRequest
    ) {
        if (payment.getAmount().compareTo(depositRequest.amount()) != 0
                || !payment.getCurrency().equalsIgnoreCase(Currency.UZS.name())
                || payment.getProvider() != depositRequest.provider()) {

            throw new IdempotencyConflictException(
                    "Idempotency key already used with different parameters"
            );
        }

        if (payment.getStatus() != PaymentStatus.PENDING) {
            throw new PaymentConflictException(
                    "Payment already processed"
            );
        }

        if (payment.getPaymentUrl() == null) {
            throw new PaymentConflictException(
                    "Payment is being processed"
            );
        }

        return new PaymentResponse(
                payment.getExternalPaymentId(),
                payment.getPaymentUrl()
        );
    }

    private boolean isIdempotencyConflict(Throwable e) {
        while (e != null) {
            if (e instanceof ConstraintViolationException ex) {
                return "uk_payment_wallet_idempotency"
                        .equals(ex.getConstraintName());
            }

            e = e.getCause();
        }
        return false;
    }



}
