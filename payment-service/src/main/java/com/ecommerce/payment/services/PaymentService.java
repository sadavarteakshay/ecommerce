package com.ecommerce.payment.services;

import com.ecommerce.payment.dtos.CreatePaymentRequestDto;
import com.ecommerce.payment.dtos.PaymentResponseDto;
import com.ecommerce.payment.entities.PaymentEntity;
import com.ecommerce.payment.entities.PaymentStatus;
import com.ecommerce.payment.exceptions.PaymentNotFoundException;
import com.ecommerce.payment.gateway.CheckoutOutcome;
import com.ecommerce.payment.gateway.CheckoutSession;
import com.ecommerce.payment.gateway.PaymentGateway;
import com.ecommerce.payment.repositories.PaymentRepository;
import com.ecommerce.payment.events.DomainEvent;
import com.ecommerce.payment.events.PaymentSucceeded;
import com.ecommerce.payment.notify.PaymentStatusChanged;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final PaymentGateway gateway;
    private final ApplicationEventPublisher events;

    public PaymentService(PaymentRepository paymentRepository, PaymentGateway gateway,
                          ApplicationEventPublisher events) {
        this.paymentRepository = paymentRepository;
        this.gateway = gateway;
        this.events = events;
    }

    /**
     * Creates the payment link for an order. Asking twice for the same order returns the first link, so
     * a retry from order-service never creates a second charge.
     * (Deliberately not @Transactional: the Stripe call should not hold a database transaction open.)
     */
    public PaymentResponseDto createPayment(CreatePaymentRequestDto request) {
        PaymentEntity existing = paymentRepository.findByOrderId(request.getOrderId()).orElse(null);
        if (existing != null) {
            return toDto(existing);
        }
        String description = request.getDescription() == null || request.getDescription().isBlank()
                ? "Order " + request.getOrderId() : request.getDescription();
        CheckoutSession session = gateway.createCheckout(request.getOrderId(), request.getAmount(),
                request.getCurrency(), description);

        PaymentEntity payment = new PaymentEntity();
        payment.setOrderId(request.getOrderId());
        payment.setUserId(request.getUserId());
        payment.setAmount(request.getAmount());
        payment.setCurrency(request.getCurrency().toUpperCase());
        payment.setProviderReference(session.reference());
        payment.setPaymentUrl(session.url());
        return toDto(paymentRepository.save(payment));
    }

    public PaymentResponseDto getByOrderId(String orderId) {
        return paymentRepository.findByOrderId(orderId).map(PaymentService::toDto)
                .orElseThrow(() -> new PaymentNotFoundException(orderId));
    }

    /**
     * Moves a PENDING payment to its final status. Stripe retries webhooks, so a payment that is
     * already final is left alone and false is returned.
     */
    @Transactional
    public boolean updateStatus(String providerReference, PaymentStatus newStatus) {
        PaymentEntity payment = paymentRepository.findByProviderReference(providerReference).orElse(null);
        if (payment == null || payment.getStatus() != PaymentStatus.PENDING) {
            return false;
        }
        payment.setStatus(newStatus);
        paymentRepository.save(payment);
        events.publishEvent(new PaymentStatusChanged(payment.getOrderId(), newStatus));
        if (newStatus == PaymentStatus.SUCCEEDED) {
            events.publishEvent(new DomainEvent("payment.succeeded", payment.getOrderId(),
                    new PaymentSucceeded(payment.getOrderId(), payment.getUserId(), payment.getAmount(),
                            payment.getCurrency())));
        }
        return true;
    }

    /**
     * Used by the redirect callback. The redirect itself proves nothing (anyone can open the url), so the
     * result is read from Stripe, never taken from the request.
     *
     * @return the order id, or empty when the session is unknown
     */
    public java.util.Optional<String> settleFromGateway(String sessionId) {
        PaymentEntity payment = paymentRepository.findByProviderReference(sessionId).orElse(null);
        if (payment == null) {
            return java.util.Optional.empty();
        }
        if (payment.getStatus() == PaymentStatus.PENDING) {
            CheckoutOutcome outcome = gateway.fetchOutcome(sessionId);
            if (outcome == CheckoutOutcome.PAID) {
                updateStatus(sessionId, PaymentStatus.SUCCEEDED);
            } else if (outcome == CheckoutOutcome.EXPIRED) {
                updateStatus(sessionId, PaymentStatus.EXPIRED);
            }
        }
        return java.util.Optional.of(payment.getOrderId());
    }

    static PaymentResponseDto toDto(PaymentEntity p) {
        return new PaymentResponseDto(p.getId().toString(), p.getOrderId(), p.getAmount(), p.getCurrency(),
                p.getStatus(), p.getPaymentUrl());
    }
}
