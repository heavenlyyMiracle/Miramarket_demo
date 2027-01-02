package uz.miramarket.order.api;

import java.math.BigDecimal;
import java.time.Instant;
import uz.miramarket.order.domain.OrderStatus;

public record OrderResponse(
        Long id,
        Long listingId,
        String buyerId,
        String sellerId,
        String buyerUsername,
        String sellerUsername,
        String title,
        String description,
        BigDecimal unitPrice,
        int quantity,
        BigDecimal totalPrice,
        OrderStatus status,
        Instant autoConfirmAt,
        String disputeReason,
        String resolution,
        Instant createdAt,
        Instant updatedAt,
        Integer reviewRating
) {}
