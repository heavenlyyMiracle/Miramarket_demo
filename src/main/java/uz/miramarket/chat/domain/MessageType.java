package uz.miramarket.chat.domain;

public enum MessageType {

    TEXT,
    ORDER_CREATED,
    ORDER_COMPLETED,
    ORDER_CANCELED,
    ORDER_DELIVERED,
    ORDER_DISPUTED,
    DISPUTE_RESOLVED,
    ADMIN_REPLY,
    ORDER_AUTO_CONFIRMED
}
