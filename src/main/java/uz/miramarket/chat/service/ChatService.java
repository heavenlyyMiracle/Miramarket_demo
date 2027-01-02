package uz.miramarket.chat.service;

import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.miramarket.chat.api.MessageResponse;
import uz.miramarket.chat.api.SendMessageRequest;
import uz.miramarket.chat.domain.Chat;
import uz.miramarket.chat.domain.Message;
import uz.miramarket.chat.domain.MessageType;
import uz.miramarket.chat.repository.ChatRepository;
import uz.miramarket.chat.repository.MessageRepository;
import uz.miramarket.common.exception.ChatCreationConflictException;
import uz.miramarket.common.exception.ChatForbiddenException;
import uz.miramarket.common.exception.ChatNotFoundException;
import uz.miramarket.common.exception.OrderNotFoundException;
import uz.miramarket.common.exception.SelfChatException;
import uz.miramarket.order.domain.Order;
import uz.miramarket.order.domain.OrderStatus;
import uz.miramarket.order.repository.OrderRepository;
import uz.miramarket.user.domain.User;
import uz.miramarket.user.repository.UserRepository;

@Service
@RequiredArgsConstructor
public class ChatService {

    private final ChatRepository chatRepository;
    private final OrderRepository orderRepository;
    private final MessageRepository messageRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public Page<MessageResponse> getMessages(Long orderId, Long afterId, Pageable pageable,
                                             Authentication authentication) {

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException("Order not found"));

        if (!isParticipant(order, authentication)) {
            requireDisputeAdmin(order, authentication);
            return messageRepository.findByOrderAndIdGreaterThan(order, afterId == null ? 0L : afterId, pageable)
                    .map(message -> toResponse(message, message.getType() == MessageType.ORDER_CREATED
                            ? order.getBuyer().getUsername() + " купил " + message.getText() + " у " + order.getSeller().getUsername()
                            : message.getText()));
        }

        var users = participants(order.getBuyer(), order.getSeller());
        Chat chat = chatRepository.findByFirstUserAndSecondUser(users.first(), users.second())
                .orElseThrow(() -> new ChatNotFoundException("Chat not found"));

        Page<Message> messages = afterId == null
                ? messageRepository.findByChat(chat, pageable)
                : messageRepository.findByChatAndIdGreaterThan(chat, afterId, pageable);
        User partner = order.getBuyer().getUsername().equals(authentication.getName())
                ? order.getSeller() : order.getBuyer();
        return messages.map(message -> toResponse(message, messageText(message, partner)));
    }

    @Transactional
    public MessageResponse sendMessage(Long orderId, SendMessageRequest request, Authentication authentication) {

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException("Order not found"));


        if (!isParticipant(order, authentication)) {
            requireDisputeAdmin(order, authentication);
            User admin = userRepository.findByUsername(authentication.getName())
                    .orElseThrow(() -> new ChatForbiddenException("Admin not found"));
            return toResponse(saveMessage(order, admin, MessageType.ADMIN_REPLY, request.text()), request.text());
        }

        User sender = getSender(order.getSeller(), order.getBuyer(), authentication);
        Message message = saveMessage(order, sender, MessageType.TEXT, request.text());
        return toResponse(message, message.getText());
    }

    @Transactional
    public Chat recordPurchase(Order order) {
        String item = "«" + order.getTitle() + "»";
        if (order.getQuantity() > 1) {
            item += " × " + order.getQuantity();
        }
        return saveMessage(order, order.getBuyer(), MessageType.ORDER_CREATED, item).getChat();
    }

    @Transactional
    public Chat recordDelivery(Order order) {
        return saveMessage(order, order.getSeller(), MessageType.ORDER_DELIVERED,
                "Продавец передал товар по заказу №" + order.getId()).getChat();
    }

    @Transactional
    public Chat recordConfirmation(Order order) {
        return saveMessage(order, order.getBuyer(), MessageType.ORDER_COMPLETED,
                "Покупатель подтвердил получение товара по заказу №" + order.getId()).getChat();
    }

    @Transactional
    public void recordDispute(Order order, User opener) {
        String role = opener.getId().equals(order.getBuyer().getId()) ? "Покупатель" : "Продавец";
        saveMessage(order, opener, MessageType.ORDER_DISPUTED,
                role + " открыл спор по заказу №" + order.getId() + ". " + order.getDisputeReason());
    }

    @Transactional
    public void recordResolution(Order order, User admin) {
        String outcome = order.getStatus() == OrderStatus.CANCELLED
                ? "Заказ отменён. Деньги возвращены покупателю." : "Заказ завершён в пользу продавца.";
        saveMessage(order, admin, MessageType.DISPUTE_RESOLVED,
                "Администратор закрыл спор по заказу №" + order.getId() + ". " + outcome + " " + order.getResolution());
    }

    @Transactional
    public void recordAutoConfirmation(Order order) {
        String autoConfirmMessage = "Заказ №" + order.getId() + " автоматически завершён, поскольку покупатель не подтвердил получение товара в установленный срок.";
        saveMessage(order, order.getBuyer(), MessageType.ORDER_AUTO_CONFIRMED, autoConfirmMessage);
    }

    private Message saveMessage(Order order, User sender, MessageType type, String text) {
        Message message = Message.builder()
                .text(text)
                .type(type)
                .order(order)
                .chat(getOrCreate(order.getBuyer(), order.getSeller()))
                .sender(sender)
                .build();
        return messageRepository.save(message);
    }

    private void requireDisputeAdmin(Order order, Authentication authentication) {
        if (order.getStatus() != OrderStatus.DISPUTED || authentication.getAuthorities().stream()
                .noneMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()))) {
            throw new ChatForbiddenException("Chat forbidden");
        }
    }

    private boolean isParticipant(Order order, Authentication authentication) {
        String sellerUsername = order.getSeller().getUsername();
        String buyerUsername = order.getBuyer().getUsername();

        return sellerUsername.equals(authentication.getName()) || buyerUsername.equals(authentication.getName());
    }

    @Transactional
    public Chat getOrCreate(User buyer, User seller) {
        var users = participants(buyer, seller);
        return chatRepository.findByFirstUserAndSecondUser(users.first(), users.second())
                .orElseGet(() -> createChat(users.first(), users.second()));
    }

    private record Participants(User first, User second) {}

    private Participants participants(User buyer, User seller) {
        int compare = buyer.getId().compareTo(seller.getId());
        if (compare == 0) {
            throw new SelfChatException("Cannot create a chat with yourself");
        }
        return compare < 0 ? new Participants(buyer, seller) : new Participants(seller, buyer);
    }

    private Chat createChat(User firstUser, User secondUser) {

        Chat chat = Chat.builder()
                .firstUser(firstUser)
                .secondUser(secondUser)
                .build();

        try {
            return chatRepository.saveAndFlush(chat);
        } catch (DataIntegrityViolationException e) {
            if (isChatCreationConflict(e)){
                throw new ChatCreationConflictException(e.getMessage(),e);
            }
            else {
                throw e;
            }
        }
    }

    private boolean isChatCreationConflict(Throwable ex) {

        while (ex != null) {

            if (ex instanceof ConstraintViolationException exception) {
                return "uk_chat_users".equals(exception.getConstraintName());
            }
            ex = ex.getCause();
        }
        return false;
    }

    private User getSender(User seller, User buyer, Authentication authentication) {
        return seller.getUsername().equals(authentication.getName()) ?  seller : buyer;
    }

    private String messageText(Message message, User partner) {
        if (message.getType() != MessageType.ORDER_CREATED) {
            return message.getText();
        }
        // Roles can change between orders in the same chat. The purchase sender is always its buyer.
        String purchase = message.getSender().getId().equals(partner.getId())
                ? partner.getUsername() + " купил у вас " + message.getText()
                : "Вы купили " + message.getText() + " у " + partner.getUsername();
        return purchase + " · Заказ №" + message.getOrder().getId();
    }

    private MessageResponse toResponse(Message message, String text) {
        return new MessageResponse(
                message.getId(),
                message.getOrder().getId(),
                message.getSender().getId(),
                message.getSender().getUsername(),
                message.getType(),
                text,
                message.getCreatedAt()
        );
    }


}
