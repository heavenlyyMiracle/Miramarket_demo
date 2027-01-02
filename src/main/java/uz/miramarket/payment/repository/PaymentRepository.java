package uz.miramarket.payment.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import uz.miramarket.payment.domain.Payment;
import uz.miramarket.payment.domain.PaymentProviderType;
import uz.miramarket.payment.domain.PaymentStatus;
import uz.miramarket.wallet.domain.Wallet;

import org.springframework.data.domain.Pageable;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {

    Optional<Payment> findByProviderAndExternalPaymentId(
            PaymentProviderType provider,
            String externalPaymentId
    );

    Optional<Payment> findByWalletAndIdempotencyKey(
            Wallet wallet,
            UUID idempotencyKey
    );


    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
        UPDATE Payment p
        SET p.status = :newStatus,
            p.completedAt = :completedAt,
            p.version = p.version + 1
        WHERE p.id = :paymentId
          AND p.status = :expectedStatus
        """)
    int updatePaymentStatus(
            @Param("paymentId") UUID paymentId,
            @Param("expectedStatus") PaymentStatus expectedStatus,
            @Param("newStatus") PaymentStatus newStatus,
            @Param("completedAt") Instant completedAt
    );

    @Query("""
        
        UPDATE Payment p
        SET p.retryCount = p.retryCount + 1,
        p.lastRetryAt = :now,
        p.version = p.version + 1
        WHERE p.id = :paymentId
                 AND p.paymentUrl is null
                 AND p.externalPaymentId is null
                 AND p.retryCount < :maxRetries
                 AND p.createdAt >= :createdAfter
                 AND p.createdAt <= :retryBefore
                 AND (p.lastRetryAt is null or p.lastRetryAt <= :retryBefore)
                 AND p.status = :status
        """)
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    int registerRecoveryAttempt(UUID paymentId, PaymentStatus status, Instant now, Instant retryBefore, Instant createdAfter, int maxRetries);


    @Query("""
        from Payment p
        WHERE p.paymentUrl is null
                 AND p.externalPaymentId is null
                 AND p.retryCount < :maxRetries
                 AND p.createdAt >= :createdAfter
                 AND p.createdAt <= :retryBefore
                 AND (p.lastRetryAt is null or p.lastRetryAt <= :retryBefore)
                 AND p.status = :status
        ORDER BY p.createdAt ASC, p.id ASC
        """)
    List<Payment> findPaymentsForRecovery(PaymentStatus status, Instant createdAfter, Instant retryBefore, int maxRetries,Pageable pageable);




}
