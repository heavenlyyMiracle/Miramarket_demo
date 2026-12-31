package uz.miramarket.common.exception;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RestController;
import uz.miramarket.payment.exception.PaymentNotFoundException;
import uz.miramarket.payment.exception.PaymentProviderException;
import uz.miramarket.wallet.exception.WalletNotFoundException;

import java.util.stream.Stream;

import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GlobalExceptionHandlerTest {
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new TestController())
            .setControllerAdvice(new GlobalExceptionHandler()).build();

    static Stream<Arguments> errors() {
        return Stream.of(
                arguments(new InvalidImageException("Invalid image"), 400, "Invalid image"),
                arguments(new InvalidOrderStatusException("Invalid status"), 400, "Invalid status"),
                arguments(new ReviewForbiddenException("Forbidden"), 403, "Forbidden"),
                arguments(new SelfChatException("Cannot chat with yourself"), 403, "Cannot chat with yourself"),
                arguments(new FrozenMoneyNotFoundException("Funds missing"), 404, "Funds missing"),
                arguments(new ImageNotFoundException("Image missing"), 404, "Image missing"),
                arguments(new PaymentNotFoundException("Payment missing"), 404, "Payment missing"),
                arguments(new WalletNotFoundException("Wallet missing"), 404, "Wallet missing"),
                arguments(new ReviewAlreadyExistsException("Already reviewed"), 409, "Already reviewed"),
                arguments(new ChatCreationConflictException("SQL details"), 409, "Chat creation conflict"),
                arguments(new ImageStorageException("Internal path"), 500, "Failed to save image"),
                arguments(new PaymentProviderException("Provider details"), 502, "Payment provider error")
        );
    }

    @ParameterizedTest
    @MethodSource("errors")
    void returnsApiError(RuntimeException exception, int code, String message) throws Exception {
        mvc.perform(get("/test").requestAttr("exception", exception))
                .andExpect(status().is(code))
                .andExpect(jsonPath("$.code").value(code))
                .andExpect(jsonPath("$.message").value(message))
                .andExpect(jsonPath("$.requestURI").value("/test"));
    }

    @RestController
    static class TestController {
        @GetMapping("/test")
        void fail(@RequestAttribute("exception") RuntimeException exception) {
            throw exception;
        }
    }
}
