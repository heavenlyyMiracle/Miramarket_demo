package uz.miramarket.order.api;

public record CreateOrderResponse(

        OrderResponse order,

        String chatId


) {
}
