package uz.miramarket.order.api;

import uz.miramarket.order.domain.OrderStatus;

import java.time.Instant;

public record ChatOrder(Long id, String title, int quantity, OrderStatus status, String buyerId, String sellerId,
                        Instant autoConfirmAt) {}
