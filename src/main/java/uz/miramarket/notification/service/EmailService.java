package uz.miramarket.notification.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private final JavaMailSender mailSender;
    private final String sender;

    public EmailService(JavaMailSender mailSender, @Value("${spring.mail.username}") String sender) {
        this.mailSender = mailSender;
        this.sender = sender;
    }

    public void sendOtp(String email, String code) {

        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom(sender);
        message.setTo(email);
        message.setSubject("MiraMarket — Код подтверждения");
        message.setText("""
                Ваш код подтверждения: %s

                Код действителен 5 минут.
                Никому не сообщайте этот код.

                Команда MiraMarket
                """.formatted(code));

        mailSender.send(message);
    }
}
