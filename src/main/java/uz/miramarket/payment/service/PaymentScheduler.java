package uz.miramarket.payment.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import uz.miramarket.payment.domain.Payment;
import uz.miramarket.payment.domain.PaymentStatus;
import uz.miramarket.payment.repository.PaymentRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Component
@Slf4j
@RequiredArgsConstructor
public class PaymentScheduler {


    private final PaymentRepository paymentRepository;
    private final PaymentService paymentService;

    @Scheduled(fixedRate = 60000)
    public void schedulePayments() {

        Instant now = Instant.now();

        Instant createdAfter = now.minus(10, ChronoUnit.MINUTES);
        Instant retryBefore =  now.minus(5, ChronoUnit.MINUTES);

        Iterable<Payment> paymentsForRecovery = paymentRepository.findPaymentsForRecovery(PaymentStatus.PENDING, createdAfter, retryBefore, 5, PageRequest.of(0, 100));

        for (Payment payment : paymentsForRecovery) {
            try {
                paymentService.recoverPayment(payment.getId());
            } catch (Exception e) {
                log.error("Payment could not be recovered: {}", payment.getId(), e);
            }
        }


    }






}
