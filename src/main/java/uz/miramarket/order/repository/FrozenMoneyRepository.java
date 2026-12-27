package uz.miramarket.order.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import uz.miramarket.order.domain.FrozenMoney;
import uz.miramarket.order.domain.Order;

import java.util.Optional;

public interface FrozenMoneyRepository extends JpaRepository<FrozenMoney, Long> {
    Optional<FrozenMoney> findByOrder(Order order);
}
