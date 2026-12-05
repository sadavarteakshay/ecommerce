package com.ecommerce.payment.services;

import com.ecommerce.payment.entities.PaymentStatus;
import com.ecommerce.payment.entities.ProcessedWebhookEvent;
import com.ecommerce.payment.repositories.ProcessedWebhookEventRepository;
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
import org.springframework.transaction.annotation.Transactional;

/** Checks the Stripe-Signature header, then turns the event into a payment status change. */
@Service
public class WebhookService {

    private static final Logger log = LoggerFactory.getLogger(WebhookService.class);

    private final PaymentService paymentService;
    private final ProcessedWebhookEventRepository processedEvents;
    private final ObjectMapper objectMapper;
    private final String webhookSecret;

    public WebhookService(PaymentService paymentService, ProcessedWebhookEventRepository processedEvents,
                          ObjectMapper objectMapper,
                          @Value("${stripe.webhook-secret:}") String webhookSecret) {
        this.paymentService = paymentService;
        this.processedEvents = processedEvents;
        this.objectMapper = objectMapper;
        this.webhookSecret = webhookSecret;
    }

    /** One transaction: the event is marked processed only if its effect was saved too, so a failure can be retried. */
    @Transactional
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

        if (processedEvents.existsById(event.getId())) {
            log.info("Stripe event {} was already handled, ignoring the repeat", event.getId());
            return;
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
        processedEvents.save(new ProcessedWebhookEvent(event.getId(), event.getType()));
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
