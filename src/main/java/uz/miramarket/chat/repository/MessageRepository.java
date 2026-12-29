package uz.miramarket.chat.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import uz.miramarket.chat.domain.Chat;
import uz.miramarket.chat.domain.Message;
import uz.miramarket.order.domain.Order;

public interface MessageRepository extends JpaRepository<Message, Long> {

    Page<Message> findByChat(Chat chat, Pageable pageable);

    Page<Message> findByChatAndIdGreaterThan(Chat chat, Long afterId, Pageable pageable);

    Page<Message> findByOrderAndIdGreaterThan(Order order, Long afterId, Pageable pageable);
}
