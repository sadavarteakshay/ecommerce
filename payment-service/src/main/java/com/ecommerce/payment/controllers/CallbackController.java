package com.ecommerce.payment.controllers;

import com.ecommerce.payment.services.PaymentService;
import java.net.URI;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * Where Stripe sends the customer's browser after checkout. The redirect target is fixed in configuration
 * (only the order id is appended), so this cannot be used as an open redirect.
 */
@RestController
@RequestMapping("/payments/callback")
public class CallbackController {

    private static final Logger log = LoggerFactory.getLogger(CallbackController.class);

    private final PaymentService paymentService;
    private final String successUrl;
    private final String cancelUrl;

    public CallbackController(PaymentService paymentService,
                              @Value("${storefront.success-url}") String successUrl,
                              @Value("${storefront.cancel-url}") String cancelUrl) {
        this.paymentService = paymentService;
        this.successUrl = successUrl;
        this.cancelUrl = cancelUrl;
    }

    @GetMapping("/success")
    public ResponseEntity<Void> success(@RequestParam("session_id") String sessionId) {
        UriComponentsBuilder target = UriComponentsBuilder.fromUriString(successUrl);
        try {
            paymentService.settleFromGateway(sessionId).ifPresent(orderId -> target.queryParam("orderId", orderId));
        } catch (RuntimeException e) {
            // Stripe unreachable: the webhook or the scheduled checks will settle it, the customer still gets redirected
            log.warn("Could not confirm session {} on return: {}", sessionId, e.getMessage());
        }
        return redirect(target.build().toUri());
    }

    @GetMapping("/cancel")
    public ResponseEntity<Void> cancel() {
        return redirect(URI.create(cancelUrl));
    }

    private ResponseEntity<Void> redirect(URI to) {
        return ResponseEntity.status(HttpStatus.FOUND).header(HttpHeaders.LOCATION, to.toString()).build();
    }
}
