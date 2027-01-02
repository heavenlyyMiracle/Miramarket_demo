package uz.miramarket.payment.domain;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import uz.miramarket.wallet.domain.Wallet;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "payments",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_payment_provider_external_id",
                        columnNames = {"provider", "external_payment_id"}
                ),
                @UniqueConstraint(
                        name = "uk_payment_wallet_idempotency",
                        columnNames = {"wallet_id", "idempotency_key"}
                )
        }
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "wallet_id", nullable = false)
    private Wallet wallet;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentProviderType provider;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentStatus status;

    @Column(name = "external_payment_id")
    private String externalPaymentId;

    @Column(columnDefinition = "TEXT")
    private String paymentUrl;

    @CreationTimestamp
    private Instant createdAt;

    private Instant completedAt;

    @Version
    private Long version;

    @Column(name = "idempotency_key", nullable = false)
    private UUID idempotencyKey;

    @Column(nullable = false)
    @Builder.Default
    private Integer retryCount = 0;

    private Instant lastRetryAt;


}