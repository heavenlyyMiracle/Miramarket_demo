package uz.miramarket.notification.event;

public record OtpGeneratedEvent(
        String email,
        String code
) {}