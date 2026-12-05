package com.ecommerce.order.dtos;

import java.math.BigDecimal;
import java.util.List;

public record CartResponseDto(List<CartItemResponseDto> items, BigDecimal total) {
}
