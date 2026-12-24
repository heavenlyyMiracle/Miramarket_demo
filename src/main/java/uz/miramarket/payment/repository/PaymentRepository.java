package uz.miramarket.payment.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import uz.miramarket.payment.domain.Payment;
import uz.miramarket.payment.domain.PaymentProviderType;
import uz.miramarket.payment.domain.PaymentStatus;
import uz.miramarket.wallet.domain.Wallet;

import java.time.Instant;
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

}
