package uz.miramarket.miramarket.order.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import uz.miramarket.miramarket.order.enums.DisputeDecision;

public record ResolveDisputeRequest(
        @NotNull DisputeDecision decision,
        @NotBlank @Size(max = 2000) String resolution
) {}
