package uz.miramarket.order.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import uz.miramarket.order.domain.Order;

public interface OrderRepository extends JpaRepository<Order, Long> {
}
