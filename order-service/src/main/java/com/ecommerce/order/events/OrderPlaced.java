package com.ecommerce.order.events;

import java.math.BigDecimal;

/** Payload of the order.placed topic. */
public record OrderPlaced(String orderId, String userId, BigDecimal totalAmount, String currency, int itemCount) {
}
