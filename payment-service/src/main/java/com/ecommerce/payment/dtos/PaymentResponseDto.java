package com.ecommerce.payment.dtos;

import com.ecommerce.payment.entities.PaymentStatus;
import java.math.BigDecimal;

public record PaymentResponseDto(String id, String orderId, BigDecimal amount, String currency,
                                 PaymentStatus status, String paymentUrl) {
}
