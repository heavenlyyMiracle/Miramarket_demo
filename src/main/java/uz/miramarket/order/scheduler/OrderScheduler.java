package uz.miramarket.order.scheduler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import uz.miramarket.order.domain.Order;
import uz.miramarket.order.domain.OrderStatus;
import uz.miramarket.order.repository.OrderRepository;
import uz.miramarket.order.service.OrderService;

import java.time.Instant;
import java.util.List;

@Component
@Slf4j
@RequiredArgsConstructor
public class OrderScheduler {

    private final OrderRepository orderRepository;
    private final OrderService orderService;

    @Scheduled(fixedDelay = 60000)
    public void scheduledAutoConfirm() {

        List<Order> autoConfirmList = orderRepository.findTop100ByStatusAndAutoConfirmAtLessThanEqualOrderByAutoConfirmAtAsc(OrderStatus.DELIVERED, Instant.now());

        for (Order order : autoConfirmList) {
            try {
                orderService.autoConfirm(order.getId());
            }catch (Exception e){
                log.error("Failed to auto-confirm order with id: {}", order.getId(), e);
            }
        }
    }


}
