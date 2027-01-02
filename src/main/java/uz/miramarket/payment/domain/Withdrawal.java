package uz.miramarket.payment.domain;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import uz.miramarket.wallet.domain.Wallet;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "withdrawals", uniqueConstraints = {
        @UniqueConstraint(
                name = "uk_withdrawal_wallet_idempotency",
                columnNames = {
                "wallet_id", "idempotency_key"
        }),
        @UniqueConstraint(
                name = "uk_external_transfer_provider",
                columnNames = {
                        "external_transfer_id", "provider"
                }
        ),
        @UniqueConstraint(
                name = "uk_external_payout_provider",
                columnNames = {
                        "external_payout_id", "provider"
                }
        )
})
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Builder
public class Withdrawal {


    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "wallet_id", nullable = false)
    private Wallet wallet;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private WithdrawalProviderType provider;

    @Column(name = "external_transfer_id")
    private String externalTransferId;

    @Column(name = "external_payout_id")
    private String externalPayoutId;

    @Column(length = 500)
    private String failureReason;

    @Column(nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    @Column(nullable = false)
    private WithdrawalStatus status = WithdrawalStatus.PENDING;

    @Column(name = "idempotency_key", nullable = false, updatable = false)
    private UUID idempotencyKey;

    @CreationTimestamp
    @Column(updatable = false)
    private Instant createdAt;

    private Instant processedAt;

    @Version
    private Long version;





}
