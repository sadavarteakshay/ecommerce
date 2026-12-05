package com.ecommerce.order.services;

import com.ecommerce.order.clients.PaymentClient;
import com.ecommerce.order.clients.PaymentInfo;
import com.ecommerce.order.dtos.OrderResponseDto;
import com.ecommerce.order.entities.OrderStatus;
import com.ecommerce.order.exceptions.InvalidRequestException;
import com.ecommerce.order.exceptions.UpstreamException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Puts orders and payments together. Deliberately not transactional: the calls to payment-service
 * are slow network calls and must not hold a database transaction; each OrderService call is its own transaction.
 */
@Service
public class OrderCheckoutService {

    private static final Logger log = LoggerFactory.getLogger(OrderCheckoutService.class);

    private final OrderService orderService;
    private final PaymentClient paymentClient;

    public OrderCheckoutService(OrderService orderService, PaymentClient paymentClient) {
        this.orderService = orderService;
        this.paymentClient = paymentClient;
    }

    /** Places the order, then asks for a payment link. If payment-service is down the order stays CREATED and can be paid later. */
    public OrderResponseDto checkout(String userId) {
        OrderResponseDto order = orderService.placeOrder(userId);
        try {
            return startPayment(userId, order);
        } catch (UpstreamException e) {
            log.warn("Order {} created but no payment link yet: {}", order.id(), e.getMessage());
            return order;
        }
    }

    /** Retry for an order that has no payment link yet. */
    public OrderResponseDto pay(String userId, String orderId) {
        OrderResponseDto order = orderService.getOrder(userId, orderId);
        if (order.status() == OrderStatus.PENDING_PAYMENT && order.paymentUrl() != null) {
            return order;
        }
        if (order.status() != OrderStatus.CREATED) {
            throw new InvalidRequestException("Order is " + order.status() + " and cannot be paid");
        }
        return startPayment(userId, order);
    }

    /** Reads an order; if it is waiting for payment, first checks with payment-service in case the news was missed. */
    public OrderResponseDto get(String userId, String orderId) {
        OrderResponseDto order = orderService.getOrder(userId, orderId);
        if (order.status() == OrderStatus.PENDING_PAYMENT) {
            try {
                PaymentInfo payment = paymentClient.findByOrderId(orderId).orElse(null);
                if (payment != null) {
                    return orderService.applyPaymentStatus(orderId, payment.status());
                }
            } catch (UpstreamException e) {
                log.debug("Could not refresh payment status of {}: {}", orderId, e.getMessage());
            }
        }
        return order;
    }

    private OrderResponseDto startPayment(String userId, OrderResponseDto order) {
        PaymentInfo payment = paymentClient.createPayment(order.id(), userId, order.totalAmount(), order.currency());
        return orderService.recordPaymentLink(order.id(), payment.paymentUrl());
    }
}
