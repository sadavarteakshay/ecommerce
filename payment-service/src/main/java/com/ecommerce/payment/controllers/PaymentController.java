package com.ecommerce.payment.controllers;

import com.ecommerce.payment.dtos.CreatePaymentRequestDto;
import com.ecommerce.payment.dtos.PaymentResponseDto;
import com.ecommerce.payment.services.PaymentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Internal API: only other services (ROLE_SERVICE) call it. Customers get the link through order-service. */
@RestController
@RequestMapping("/payments")
@PreAuthorize("hasRole('SERVICE')")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping
    public ResponseEntity<PaymentResponseDto> create(@Valid @RequestBody CreatePaymentRequestDto request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(paymentService.createPayment(request));
    }

    @GetMapping("/order/{orderId}")
    public PaymentResponseDto getByOrder(@PathVariable String orderId) {
        return paymentService.getByOrderId(orderId);
    }
}
