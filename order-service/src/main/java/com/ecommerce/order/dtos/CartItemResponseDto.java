package com.ecommerce.order.dtos;

import java.math.BigDecimal;

public record CartItemResponseDto(String productId, String title, BigDecimal unitPrice, int quantity,
                                  BigDecimal lineTotal) {
}
