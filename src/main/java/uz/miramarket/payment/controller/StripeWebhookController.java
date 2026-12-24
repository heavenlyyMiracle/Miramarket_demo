package uz.miramarket.payment.controller;
import com.stripe.model.Event;
import com.stripe.net.Webhook;
import com.stripe.exception.SignatureVerificationException;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.beans.factory.annotation.Value;
import com.stripe.model.checkout.Session;

@Slf4j
@RestController
@RequestMapping("/api/webhooks/stripe")
public class StripeWebhookController {

    @Value("${stripe.webhook-secret}")
    private String webhookSecret;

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

                log.info("Session ID: {}", session.getId());
                log.info("Payment status: {}", session.getPaymentStatus());
            }

            default -> log.debug("Ignored event: {}", event.getType());
        }

        return ResponseEntity.ok().build();
    }
}
