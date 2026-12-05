package com.ecommerce.payment.notify;

import com.ecommerce.payment.entities.PaymentStatus;

/** Tells order-service how a payment ended. An interface so tests (and later Kafka) can replace the HTTP call. */
public interface OrderNotifier {

    void paymentStatusChanged(String orderId, PaymentStatus status);
}
