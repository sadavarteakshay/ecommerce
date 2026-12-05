package com.ecommerce.payment.services;

import com.ecommerce.payment.entities.PaymentStatus;
import com.ecommerce.payment.exceptions.InvalidWebhookException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.stripe.exception.SignatureVerificationException;
import com.stripe.model.Event;
import com.stripe.net.Webhook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/** Checks the Stripe-Signature header, then turns the event into a payment status change. */
@Service
public class WebhookService {

    private static final Logger log = LoggerFactory.getLogger(WebhookService.class);

    private final PaymentService paymentService;
    private final ObjectMapper objectMapper;
    private final String webhookSecret;

    public WebhookService(PaymentService paymentService, ObjectMapper objectMapper,
                          @Value("${stripe.webhook-secret:}") String webhookSecret) {
        this.paymentService = paymentService;
        this.objectMapper = objectMapper;
        this.webhookSecret = webhookSecret;
    }

    public void handle(String payload, String signatureHeader) {
        if (webhookSecret.isBlank()) {
            throw new InvalidWebhookException("STRIPE_WEBHOOK_SECRET is not configured", null);
        }
        if (signatureHeader == null) {
            throw new InvalidWebhookException("Missing Stripe-Signature header", null);
        }
        Event event;
        try {
            event = Webhook.constructEvent(payload, signatureHeader, webhookSecret);
        } catch (SignatureVerificationException e) {
            throw new InvalidWebhookException("Invalid Stripe signature", e);
        }

        PaymentStatus newStatus = switch (event.getType()) {
            case "checkout.session.completed", "checkout.session.async_payment_succeeded" -> PaymentStatus.SUCCEEDED;
            case "checkout.session.async_payment_failed" -> PaymentStatus.FAILED;
            case "checkout.session.expired" -> PaymentStatus.EXPIRED;
            default -> null;
        };
        if (newStatus == null) {
            log.debug("Ignoring Stripe event {}", event.getType());
            return;
        }
        String sessionId = sessionId(payload);
        boolean changed = paymentService.updateStatus(sessionId, newStatus);
        log.info("Stripe event {} for {} -> {} (changed={})", event.getType(), sessionId, newStatus, changed);
    }

    private String sessionId(String payload) {
        try {
            JsonNode id = objectMapper.readTree(payload).path("data").path("object").path("id");
            if (id.isMissingNode() || id.asText().isBlank()) {
                throw new InvalidWebhookException("Event has no session id", null);
            }
            return id.asText();
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            throw new InvalidWebhookException("Unreadable event body", e);
        }
    }
}
