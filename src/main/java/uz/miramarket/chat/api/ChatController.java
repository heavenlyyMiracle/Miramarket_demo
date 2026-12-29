package uz.miramarket.chat.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import uz.miramarket.chat.service.ChatService;
import uz.miramarket.common.api.PageResponse;

@RestController
@RequestMapping("/api/orders/{orderId}/messages")
@RequiredArgsConstructor
@Tag(name = "Чат", description = "Общая переписка покупателя и продавца. Доступ проверяется по заказу.")
public class ChatController {

    private final ChatService chatService;

    @GetMapping
    @Operation(summary = "Получить сообщения",
            description = "Без afterId история идёт от новых сообщений к старым. "
                    + "С afterId возвращаются сообщения с большим ID по возрастанию. Нумерация страниц начинается с 1.")
    public PageResponse<MessageResponse> getMessages(
            @PathVariable @Min(1) Long orderId,
            @RequestParam(required = false) @Min(0) Long afterId,
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            Authentication authentication
    ) {
        var direction = afterId == null ? Sort.Direction.DESC : Sort.Direction.ASC;
        var pageable = PageRequest.of(page - 1, size, direction, "id");
        return PageResponse.from(chatService.getMessages(orderId, afterId, pageable, authentication));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Отправить сообщение от имени текущего пользователя")
    public MessageResponse sendMessage(
            @PathVariable @Min(1) Long orderId,
            @Valid @RequestBody SendMessageRequest request,
            Authentication authentication
    ) {
        return chatService.sendMessage(orderId, request, authentication);
    }
}
