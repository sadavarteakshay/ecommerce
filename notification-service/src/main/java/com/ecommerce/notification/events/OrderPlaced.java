package com.ecommerce.notification.events;

import java.math.BigDecimal;

/** Payload of order.placed (the producer is order-service). */
public record OrderPlaced(String orderId, String userId, BigDecimal totalAmount, String currency, int itemCount) {
}
