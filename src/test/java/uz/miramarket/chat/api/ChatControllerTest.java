package uz.miramarket.chat.api;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import uz.miramarket.chat.domain.MessageType;
import uz.miramarket.chat.service.ChatService;
import uz.miramarket.common.exception.ChatForbiddenException;
import uz.miramarket.common.exception.ChatNotFoundException;
import uz.miramarket.common.exception.GlobalExceptionHandler;

import java.time.Instant;
import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ChatControllerTest {
    private static final String URL = "/api/orders/12/messages";
    private final ChatService service = mock(ChatService.class);
    private final TestingAuthenticationToken user = new TestingAuthenticationToken("buyer", null);
    private final MessageResponse message = new MessageResponse(7L, 12L, "u1", "buyer", MessageType.TEXT, "Привет", Instant.now());
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new ChatController(service))
            .setControllerAdvice(new GlobalExceptionHandler()).build();

    @Test
    void historyUsesOneBasedPagesAndNewestFirst() throws Exception {
        var page = PageRequest.of(1, 20, Sort.Direction.DESC, "id");
        when(service.getMessages(12L, null, page, user)).thenReturn(new PageImpl<>(List.of(message), page, 21));

        mvc.perform(get(URL).principal(user).param("page", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].id").value(7))
                .andExpect(jsonPath("$.page").value(2))
                .andExpect(jsonPath("$.maxPage").value(2));
    }

    @Test
    void updatesPassCursorAndUseAscendingIds() throws Exception {
        var page = PageRequest.of(0, 10, Sort.Direction.ASC, "id");
        when(service.getMessages(12L, 6L, page, user)).thenReturn(new PageImpl<>(List.of(message), page, 1));

        mvc.perform(get(URL).principal(user).param("afterId", "6").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].orderId").value(12));
    }

    @Test
    void sendsAsAuthenticatedUser() throws Exception {
        when(service.sendMessage(12L, new SendMessageRequest("Привет"), user)).thenReturn(message);
        mvc.perform(post(URL).principal(user).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"Привет\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.senderUsername").value("buyer"))
                .andExpect(jsonPath("$.text").value("Привет"));
    }

    @Test
    void invalidRequestsDoNotReachService() throws Exception {
        for (var query : List.of("page=0", "size=101", "afterId=-1")) {
            mvc.perform(get(URL + "?" + query).principal(user)).andExpect(status().isBadRequest());
        }
        for (var text : List.of("  ", "x".repeat(4001))) {
            mvc.perform(post(URL).principal(user).contentType(MediaType.APPLICATION_JSON)
                    .content("{\"text\":\"" + text + "\"}")).andExpect(status().isBadRequest());
        }
        verifyNoInteractions(service);
    }

    @Test
    void reportsForbiddenAndMissingChats() throws Exception {
        when(service.getMessages(eq(12L), isNull(), any(), eq(user)))
                .thenThrow(new ChatForbiddenException("Forbidden"))
                .thenThrow(new ChatNotFoundException("Missing"));
        mvc.perform(get(URL).principal(user)).andExpect(status().isForbidden());
        mvc.perform(get(URL).principal(user)).andExpect(status().isNotFound());
    }
}
