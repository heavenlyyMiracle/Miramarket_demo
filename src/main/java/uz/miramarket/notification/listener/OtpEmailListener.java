package uz.miramarket.notification.listener;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.mail.MailSendException;
import org.springframework.context.event.EventListener;
import org.springframework.mail.MailException;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import uz.miramarket.notification.event.OtpGeneratedEvent;
import uz.miramarket.notification.service.EmailService;

import java.util.regex.Pattern;

@Slf4j
@Component
@RequiredArgsConstructor
public class OtpEmailListener {

    private static final Pattern SMTP_STATUS = Pattern.compile("^([45][0-9]{2})(?: |-)");
    private final EmailService emailService;

    @Async("emailExecutor")
    @EventListener
    public void handle(OtpGeneratedEvent event) {

        try {
            emailService.sendOtp(event.email(), event.code());
        } catch (MailException e) {
            Throwable failure = e;
            if (e instanceof MailSendException send && !send.getFailedMessages().isEmpty()) {
                failure = send.getFailedMessages().values().iterator().next();
            }
            log.error("Failed to send OTP email: {} (cause={}, smtp={})",
                    e.getClass().getSimpleName(), NestedExceptionUtils.getMostSpecificCause(failure).getClass().getSimpleName(), smtpStatus(failure));
        }
    }

    private String smtpStatus(Throwable failure) {
        for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
            if (cause.getMessage() == null) continue;
            var match = SMTP_STATUS.matcher(cause.getMessage());
            if (match.find()) return match.group(1);
        }
        return "n/a";
    }
}
