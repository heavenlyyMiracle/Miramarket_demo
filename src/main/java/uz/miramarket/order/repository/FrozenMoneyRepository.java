package uz.miramarket.order.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import uz.miramarket.order.domain.FrozenMoney;
import uz.miramarket.order.domain.FrozenMoneyStatus;
import uz.miramarket.order.domain.Order;
import uz.miramarket.order.domain.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface FrozenMoneyRepository extends JpaRepository<FrozenMoney, Long> {
    Optional<FrozenMoney> findByOrder(Order order);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<FrozenMoney> findLockedByOrder(Order order);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<FrozenMoney> findLockedById(Long id);

    @EntityGraph(attributePaths = {"order", "order.buyer", "order.seller"})
    @Query("""
        select fm from FrozenMoney fm where fm.order.status = DISPUTED
        and fm.order.buyer.username <> :admin and fm.order.seller.username <> :admin
        order by fm.order.updatedAt, fm.order.id
        """)
    Page<FrozenMoney> findForReview(String admin, Pageable pageable);


    @Query("""
    SELECT COALESCE(SUM(fm.amount), 0)
    FROM FrozenMoney fm
    WHERE fm.order.seller.id = :sellerId
    AND fm.status = :status
    """)
    BigDecimal sumAmountBySellerIdAndStatus(
            @Param("sellerId") String sellerId,
            @Param("status") FrozenMoneyStatus status
    );

    Optional<FrozenMoney> findByOrder_Id(Long orderId);



    List<FrozenMoney> findTop100ByStatusAndReleaseAtLessThanEqualAndOrder_StatusOrderByReleaseAtAsc(FrozenMoneyStatus status, Instant instant, OrderStatus orderStatus);



}
