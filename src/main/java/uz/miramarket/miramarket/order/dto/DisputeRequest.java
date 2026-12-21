package uz.miramarket.miramarket.order.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DisputeRequest(
        @NotBlank @Size(max = 2000) String reason
) {}
