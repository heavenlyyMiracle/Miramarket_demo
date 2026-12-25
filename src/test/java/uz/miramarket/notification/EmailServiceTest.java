package uz.miramarket.notification;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import uz.miramarket.notification.service.EmailService;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EmailServiceTest {
    @Test
    void sendsCodeFromConfiguredMailbox() {
        JavaMailSender sender = mock(JavaMailSender.class);
        new EmailService(sender, "sender@example.org").sendOtp("user@example.org", "012345");
        var message = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(sender).send(message.capture());
        assertEquals("sender@example.org", message.getValue().getFrom());
        assertArrayEquals(new String[]{"user@example.org"}, message.getValue().getTo());
        assertTrue(message.getValue().getText().contains("012345"));
    }
}
