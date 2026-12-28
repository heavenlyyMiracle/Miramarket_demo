package uz.miramarket.order.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import uz.miramarket.order.domain.Order;

public interface OrderRepository extends JpaRepository<Order, Long> {
    @EntityGraph(attributePaths = {"buyer", "seller"})
    Page<Order> findByBuyer_UsernameOrderByIdDesc(String username, Pageable pageable);

    @EntityGraph(attributePaths = {"buyer", "seller"})
    Page<Order> findBySeller_UsernameOrderByIdDesc(String username, Pageable pageable);
}
