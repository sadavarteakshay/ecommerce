package com.ecommerce.order.controllers;

import com.ecommerce.order.dtos.AddCartItemRequestDto;
import com.ecommerce.order.dtos.CartResponseDto;
import com.ecommerce.order.services.CartService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The cart belongs to whoever the token's subject is; there is no user id in the URL to tamper with. */
@RestController
@RequestMapping("/cart")
@PreAuthorize("hasRole('USER')")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping
    public CartResponseDto get(@AuthenticationPrincipal Jwt jwt) {
        return cartService.getCart(jwt.getSubject());
    }

    @PostMapping("/items")
    public ResponseEntity<CartResponseDto> add(@AuthenticationPrincipal Jwt jwt,
                                               @Valid @RequestBody AddCartItemRequestDto request) {
        return ResponseEntity.ok(cartService.addItem(jwt.getSubject(), request.getProductId(), request.getQuantity()));
    }

    @DeleteMapping("/items/{productId}")
    public CartResponseDto remove(@AuthenticationPrincipal Jwt jwt, @PathVariable String productId) {
        return cartService.removeItem(jwt.getSubject(), productId);
    }

    @DeleteMapping
    public ResponseEntity<Void> clear(@AuthenticationPrincipal Jwt jwt) {
        cartService.clear(jwt.getSubject());
        return ResponseEntity.noContent().build();
    }
}
