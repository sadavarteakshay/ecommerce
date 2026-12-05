package com.ecommerce.order.controllers;

import com.ecommerce.order.dtos.OrderResponseDto;
import com.ecommerce.order.dtos.PaymentStatusUpdateDto;
import com.ecommerce.order.services.OrderService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Called by payment-service when a payment reaches a final status. Not for customers. */
@RestController
@RequestMapping("/internal/orders")
@PreAuthorize("hasRole('SERVICE')")
public class InternalOrderController {

    private final OrderService orderService;

    public InternalOrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PutMapping("/{orderId}/payment-status")
    public OrderResponseDto paymentStatus(@PathVariable String orderId, @Valid @RequestBody PaymentStatusUpdateDto body) {
        return orderService.applyPaymentStatus(orderId, body.getStatus());
    }
}
