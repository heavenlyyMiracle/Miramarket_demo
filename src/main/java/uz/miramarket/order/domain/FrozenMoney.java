package uz.miramarket.order.domain;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "frozen_moneys")
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Getter
@Setter
public class FrozenMoney {


    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;


    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false, unique = true)
    private Order order;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FrozenMoneyStatus status;

    @CreationTimestamp
    private Instant createdAt;

    private Instant processedAt;

    private Instant releaseAt;

    @Version
    private Long version;






}
