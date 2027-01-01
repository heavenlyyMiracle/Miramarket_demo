package uz.miramarket.order.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import uz.miramarket.common.api.PageResponse;
import uz.miramarket.order.service.OrderService;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    public ResponseEntity<CreateOrderResponse> create(
            @Valid @RequestBody CreateOrderRequest request,
            @RequestHeader("Idempotency-Key") UUID idempotencyKey,
            Authentication authentication
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(orderService.create(request, authentication, idempotencyKey));
    }

    @GetMapping("/sales-summary")
    public SalesSummary salesSummary(Authentication authentication) {
        return orderService.getSalesSummary(authentication);
    }

    @GetMapping("/mine")
    public ResponseEntity<PageResponse<OrderResponse>> getMine(
            @RequestParam String side,
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                PageResponse.from(orderService.getMine(side, PageRequest.of(page - 1, size), authentication))
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrderResponse> getById(@PathVariable Long id, Authentication authentication) {
        return ResponseEntity.ok(orderService.getById(id, authentication));
    }

    @PostMapping("/{id}/deliver")
    public ResponseEntity<CreateOrderResponse> deliver(@PathVariable Long id, Authentication authentication) {
        return ResponseEntity.ok(orderService.deliver(id, authentication));
    }

    @GetMapping("/{id}/chat-orders")
    public List<ChatOrder> chatOrders(@PathVariable Long id, Authentication authentication) {
        return orderService.getChatOrders(id, authentication);
    }

    @PostMapping("/{id}/confirm")
    public ResponseEntity<CreateOrderResponse> confirm(@PathVariable Long id, Authentication authentication) {
        return ResponseEntity.ok(orderService.confirm(id, authentication));
    }

    @PostMapping("/{id}/dispute")
    public ResponseEntity<OrderResponse> dispute(
            @PathVariable Long id,
            @Valid @RequestBody DisputeRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(orderService.dispute(id, request, authentication));
    }
}
