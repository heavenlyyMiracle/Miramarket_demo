package uz.miramarket.order.api;

import uz.miramarket.order.domain.OrderStatus;

public record ChatOrder(Long id, String title, int quantity, OrderStatus status, String buyerId, String sellerId) {}
