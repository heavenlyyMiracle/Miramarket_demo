package uz.miramarket.miramarket.order.dto;

import java.math.BigInteger;
import java.time.Instant;
import uz.miramarket.miramarket.order.enums.OrderStatus;

public record OrderResponse(
        Long id,
        Long listingId,
        String buyerId,
        String sellerId,
        String title,
        String description,
        BigInteger unitPrice,
        int quantity,
        BigInteger totalPrice,
        OrderStatus status,
        String disputeReason,
        String resolution,
        Instant createdAt,
        Instant updatedAt
) {}
