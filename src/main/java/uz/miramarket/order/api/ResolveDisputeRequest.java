package uz.miramarket.order.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import uz.miramarket.order.domain.DisputeDecision;

public record ResolveDisputeRequest(
        @NotNull DisputeDecision decision,
        @NotBlank @Size(max = 2000) String resolution
) {}
