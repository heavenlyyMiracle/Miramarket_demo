package uz.miramarket.order.api;

import java.math.BigDecimal;

public record SalesSummary(BigDecimal held, BigDecimal releasedGross, BigDecimal refunded) {}
