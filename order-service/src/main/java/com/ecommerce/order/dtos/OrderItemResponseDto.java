package com.ecommerce.order.dtos;

import java.math.BigDecimal;

public record OrderItemResponseDto(String productId, String title, BigDecimal unitPrice, int quantity,
                                   BigDecimal lineTotal) {
}
