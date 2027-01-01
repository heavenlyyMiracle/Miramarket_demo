package uz.miramarket.order.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import uz.miramarket.order.api.ChatOrder;
import uz.miramarket.order.domain.Order;
import uz.miramarket.order.domain.OrderStatus;
import uz.miramarket.user.domain.User;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrderRepository extends JpaRepository<Order, Long> {
    @EntityGraph(attributePaths = {"buyer", "seller"})
    Page<Order> findByBuyer_UsernameOrderByIdDesc(String username, Pageable pageable);

    @EntityGraph(attributePaths = {"buyer", "seller"})
    Page<Order> findBySeller_UsernameOrderByIdDesc(String username, Pageable pageable);

    @Query("""
        select new uz.miramarket.order.api.ChatOrder(o.id, o.title, o.quantity, o.status)
        from Order o
        where (o.buyer = :viewer and o.seller = :partner and o.status in (DELIVERED, DISPUTED))
           or (o.buyer = :partner and o.seller = :viewer and o.status = DISPUTED)
        order by o.id desc
        """)
    List<ChatOrder> findChatOrders(User viewer, User partner);

    @EntityGraph(attributePaths = {"buyer", "seller"})
    @Query("""
        select o from Order o where o.status = :status
        and o.buyer.username <> :admin and o.seller.username <> :admin
        order by o.updatedAt, o.id
        """)
    Page<Order> findForReview(OrderStatus status, String admin, Pageable pageable);


    @EntityGraph(attributePaths ={"buyer", "seller"})
    Optional<Order> findDetailedById(Long id);


    @EntityGraph(attributePaths = {"listing", "buyer", "seller"})
    Optional<Order> findByBuyerIdAndIdempotencyKey(String buyerId, UUID idempotencyKey);


    UUID id(Long id);
}
