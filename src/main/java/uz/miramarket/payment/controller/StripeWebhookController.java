package uz.miramarket.payment.controller;
import com.stripe.model.Event;
import com.stripe.net.Webhook;
import com.stripe.exception.SignatureVerificationException;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.beans.factory.annotation.Value;
import com.stripe.model.checkout.Session;
import uz.miramarket.payment.domain.PaymentProviderType;
import uz.miramarket.payment.service.PaymentCompletionService;

import java.math.BigDecimal;

@Slf4j
@RestController
@RequestMapping("/api/webhooks/stripe")
public class StripeWebhookController {

    private final PaymentCompletionService paymentCompletionService;
    @Value("${stripe.webhook-secret}")
    private String webhookSecret;

    public StripeWebhookController(PaymentCompletionService paymentCompletionService) {
        this.paymentCompletionService = paymentCompletionService;
    }

    @PostMapping
    public ResponseEntity<Void> handleWebhook(
            @RequestBody String payload,
            @RequestHeader("Stripe-Signature") String signature) {

        Event event;

        try {
            event = Webhook.constructEvent(
                    payload,
                    signature,
                    webhookSecret
            );
        } catch (SignatureVerificationException e) {
            return ResponseEntity.badRequest().build();
        }

        switch (event.getType()) {

            case "checkout.session.completed",
                 "checkout.session.async_payment_succeeded" -> {

                Session session = event.getDataObjectDeserializer()
                        .getObject()
                        .filter(Session.class::isInstance)
                        .map(Session.class::cast)
                        .orElseThrow(() ->
                                new IllegalStateException("Cannot deserialize Stripe session")
                        );

                if (!"paid".equals(session.getPaymentStatus())) {
                    return ResponseEntity.ok().build();
                }

                BigDecimal amount = BigDecimal.valueOf(session.getAmountTotal())
                        .movePointLeft(2);

                paymentCompletionService.complete(
                        PaymentProviderType.STRIPE,
                        session.getId(),
                        amount,
                        session.getCurrency()
                );

            }

            default -> log.debug("Ignored event: {}", event.getType());
        }

        return ResponseEntity.ok().build();
    }
}
