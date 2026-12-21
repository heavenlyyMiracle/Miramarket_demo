package uz.miramarket.miramarket.chat.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import uz.miramarket.miramarket.chat.dto.MessageResponse;
import uz.miramarket.miramarket.chat.dto.SendMessageRequest;

@Service
public class ChatService {

    public Page<MessageResponse> getMessages(
            Long orderId,
            Long afterId,
            Pageable pageable,
            Authentication authentication
    ) {
        throw new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED);
    }

    public MessageResponse sendMessage(
            Long orderId,
            SendMessageRequest request,
            Authentication authentication
    ) {
        throw new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED);
    }
}
