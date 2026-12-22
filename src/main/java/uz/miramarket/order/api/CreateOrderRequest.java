package uz.miramarket.order.api;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CreateOrderRequest(
        @NotNull @Positive Long listingId,
        @NotNull @Positive Integer quantity
) {}
