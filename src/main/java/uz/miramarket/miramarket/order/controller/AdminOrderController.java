package uz.miramarket.miramarket.order.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import uz.miramarket.miramarket.common.dto.PageResponse;
import uz.miramarket.miramarket.order.dto.OrderResponse;
import uz.miramarket.miramarket.order.dto.ResolveDisputeRequest;
import uz.miramarket.miramarket.order.service.OrderService;

@RestController
@RequestMapping("/api/admin/orders")
@RequiredArgsConstructor
public class AdminOrderController {

    private final OrderService orderService;

    @GetMapping
    public ResponseEntity<PageResponse<OrderResponse>> getByStatus(
            @RequestParam String status,
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        return ResponseEntity.ok(
                PageResponse.from(orderService.getByStatus(status, PageRequest.of(page - 1, size)))
        );
    }

    @PostMapping("/{id}/resolve")
    public ResponseEntity<OrderResponse> resolve(
            @PathVariable Long id,
            @Valid @RequestBody ResolveDisputeRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(orderService.resolve(id, request, authentication));
    }
}
