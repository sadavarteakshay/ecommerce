package com.ecommerce.order.clients;

import java.math.BigDecimal;
import java.util.Optional;

/** Calls payment-service. An interface so tests can use a fake. */
public interface PaymentClient {

    PaymentInfo createPayment(String orderId, String userId, BigDecimal amount, String currency);

    Optional<PaymentInfo> findByOrderId(String orderId);
}
