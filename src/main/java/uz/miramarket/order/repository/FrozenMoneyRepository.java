package uz.miramarket.order.repository;

import org.springframework.data.jpa.repository.JpaRepository;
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
