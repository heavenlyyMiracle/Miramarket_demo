package uz.miramarket.chat.service;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.miramarket.chat.domain.Chat;
import uz.miramarket.chat.repository.ChatRepository;
import uz.miramarket.common.exception.ChatCreationConflictException;
import uz.miramarket.common.exception.SelfChatException;
import uz.miramarket.user.domain.User;
import org.hibernate.exception.ConstraintViolationException;

import java.util.Optional;

@Service
public class ChatService {


    private final ChatRepository chatRepository;

    public ChatService(ChatRepository chatRepository) {
        this.chatRepository = chatRepository;
    }


    @Transactional
    public Chat getOrCreate(User buyer, User seller) {

        int compare = buyer.getId().compareTo(seller.getId());

        if (compare == 0) {
            throw new SelfChatException("Cannot create a chat with yourself");
        }

        User firstUser = compare < 0 ? buyer : seller;

        User secondUser = compare < 0 ? seller : buyer;

        Optional<Chat> optionalChat = chatRepository.findByFirstUserAndSecondUser(firstUser, secondUser);


        return optionalChat.orElseGet( () -> createChat(firstUser, secondUser) );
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


}
