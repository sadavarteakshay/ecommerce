package com.ecommerce.order.clients;

import java.math.BigDecimal;

/** What order-service needs to know about a product. */
public record ProductInfo(String id, String title, BigDecimal price) {
}
