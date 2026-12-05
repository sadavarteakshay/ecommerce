package com.ecommerce.order.controllers;

import com.ecommerce.order.dtos.OrderResponseDto;
import com.ecommerce.order.services.OrderCheckoutService;
import com.ecommerce.order.services.OrderService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/orders")
@PreAuthorize("hasRole('USER')")
public class OrderController {

    private final OrderService orderService;
    private final OrderCheckoutService checkoutService;

    public OrderController(OrderService orderService, OrderCheckoutService checkoutService) {
        this.orderService = orderService;
        this.checkoutService = checkoutService;
    }

    @PostMapping
    public ResponseEntity<OrderResponseDto> place(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.status(HttpStatus.CREATED).body(checkoutService.checkout(jwt.getSubject()));
    }

    @PostMapping("/{id}/pay")
    public OrderResponseDto pay(@AuthenticationPrincipal Jwt jwt, @PathVariable String id) {
        return checkoutService.pay(jwt.getSubject(), id);
    }

    @GetMapping
    public List<OrderResponseDto> list(@AuthenticationPrincipal Jwt jwt) {
        return orderService.listOrders(jwt.getSubject());
    }

    @GetMapping("/{id}")
    public OrderResponseDto get(@AuthenticationPrincipal Jwt jwt, @PathVariable String id) {
        return checkoutService.get(jwt.getSubject(), id);
    }
}
