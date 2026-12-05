package com.ecommerce.order.dtos;

import com.ecommerce.order.entities.OrderStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record OrderResponseDto(String id, OrderStatus status, BigDecimal totalAmount, String currency,
                               String paymentUrl, LocalDateTime createdAt, List<OrderItemResponseDto> items) {
}
