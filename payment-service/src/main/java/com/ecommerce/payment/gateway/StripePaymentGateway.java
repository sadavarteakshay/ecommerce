package com.ecommerce.payment.gateway;

import com.ecommerce.payment.exceptions.GatewayException;
import com.stripe.exception.StripeException;
import com.stripe.model.checkout.Session;
import com.stripe.param.checkout.SessionCreateParams;
import java.math.BigDecimal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Creates Stripe Checkout sessions; the session url is the payment link we hand to the customer. */
@Component
public class StripePaymentGateway implements PaymentGateway {

    private final String secretKey;
    private final String successUrl;
    private final String cancelUrl;

    public StripePaymentGateway(@Value("${stripe.secret-key:}") String secretKey,
                                @Value("${stripe.success-url}") String successUrl,
                                @Value("${stripe.cancel-url}") String cancelUrl) {
        this.secretKey = secretKey;
        this.successUrl = successUrl;
        this.cancelUrl = cancelUrl;
    }

    @Override
    public CheckoutSession createCheckout(String orderId, BigDecimal amount, String currency, String description) {
        if (secretKey.isBlank()) {
            throw new GatewayException("STRIPE_SECRET_KEY is not configured", null);
        }
        SessionCreateParams params = SessionCreateParams.builder()
                .setMode(SessionCreateParams.Mode.PAYMENT)
                .setSuccessUrl(successUrl)
                .setCancelUrl(cancelUrl)
                .setClientReferenceId(orderId)
                .putMetadata("orderId", orderId)
                .addLineItem(SessionCreateParams.LineItem.builder()
                        .setQuantity(1L)
                        .setPriceData(SessionCreateParams.LineItem.PriceData.builder()
                                .setCurrency(currency.toLowerCase())
                                .setUnitAmount(toMinorUnits(amount))
                                .setProductData(SessionCreateParams.LineItem.PriceData.ProductData.builder()
                                        .setName(description).build())
                                .build())
                        .build())
                .build();
        try {
            Session session = Session.create(params,
                    com.stripe.net.RequestOptions.builder().setApiKey(secretKey)
                            .setIdempotencyKey("order-" + orderId).build());
            return new CheckoutSession(session.getId(), session.getUrl());
        } catch (StripeException e) {
            throw new GatewayException("Stripe could not create the checkout: " + e.getMessage(), e);
        }
    }

    @Override
    public CheckoutOutcome fetchOutcome(String reference) {
        if (secretKey.isBlank()) {
            throw new GatewayException("STRIPE_SECRET_KEY is not configured", null);
        }
        try {
            Session session = Session.retrieve(reference,
                    com.stripe.net.RequestOptions.builder().setApiKey(secretKey).build());
            return outcomeOf(session.getStatus(), session.getPaymentStatus());
        } catch (StripeException e) {
            throw new GatewayException("Stripe could not look up " + reference + ": " + e.getMessage(), e);
        }
    }

    static CheckoutOutcome outcomeOf(String sessionStatus, String paymentStatus) {
        if ("paid".equals(paymentStatus)) {
            return CheckoutOutcome.PAID;
        }
        if ("expired".equals(sessionStatus)) {
            return CheckoutOutcome.EXPIRED;
        }
        return CheckoutOutcome.STILL_OPEN;
    }

    /** Stripe takes whole cents (smallest currency unit), never decimals. */
    static long toMinorUnits(BigDecimal amount) {
        return amount.movePointRight(2).longValueExact();
    }
}
