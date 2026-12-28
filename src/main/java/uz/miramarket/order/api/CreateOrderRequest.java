package uz.miramarket.order.api;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record CreateOrderRequest(
        @NotNull @Positive Long listingId,
        @NotNull @Positive Integer quantity,
        @Positive BigDecimal expectedUnitPrice
) {}
