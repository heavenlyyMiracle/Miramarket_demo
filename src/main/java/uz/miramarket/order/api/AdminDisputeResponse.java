package uz.miramarket.order.api;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import uz.miramarket.order.domain.FrozenMoneyStatus;

import java.time.Instant;

public record AdminDisputeResponse(
        @JsonUnwrapped OrderResponse order,
        FrozenMoneyStatus fundsStatus,
        Instant releaseAt
) {}
