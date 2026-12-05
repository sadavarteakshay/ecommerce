package com.ecommerce.order.services;

import com.ecommerce.order.clients.ProductCatalog;
import com.ecommerce.order.clients.ProductInfo;
import com.ecommerce.order.dtos.CartItemResponseDto;
import com.ecommerce.order.dtos.CartResponseDto;
import com.ecommerce.order.entities.CartEntity;
import com.ecommerce.order.entities.CartItemEntity;
import com.ecommerce.order.exceptions.InvalidRequestException;
import com.ecommerce.order.exceptions.ProductNotFoundException;
import com.ecommerce.order.repositories.CartRepository;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** A cart stores only product ids and quantities; titles and prices are read from product-service each time. */
@Service
@Transactional
public class CartService {

    static final int MAX_QUANTITY_PER_PRODUCT = 99;

    private final CartRepository cartRepository;
    private final ProductCatalog productCatalog;

    public CartService(CartRepository cartRepository, ProductCatalog productCatalog) {
        this.cartRepository = cartRepository;
        this.productCatalog = productCatalog;
    }

    @Transactional(readOnly = true)
    public CartResponseDto getCart(String userId) {
        return cartRepository.findByUserId(userId).map(this::toResponse)
                .orElseGet(() -> new CartResponseDto(List.of(), BigDecimal.ZERO.setScale(2)));
    }

    public CartResponseDto addItem(String userId, String productId, int quantity) {
        if (quantity < 1) {
            throw new InvalidRequestException("quantity must be at least 1");
        }
        productCatalog.findById(productId).orElseThrow(() -> new ProductNotFoundException(productId));

        CartEntity cart = cartRepository.findByUserId(userId).orElseGet(() -> {
            CartEntity created = new CartEntity();
            created.setUserId(userId);
            return created;
        });
        CartItemEntity item = cart.getItems().stream()
                .filter(i -> i.getProductId().equals(productId)).findFirst().orElse(null);
        if (item == null) {
            item = new CartItemEntity();
            item.setCart(cart);
            item.setProductId(productId);
            item.setQuantity(0);
            cart.getItems().add(item);
        }
        int newQuantity = item.getQuantity() + quantity;
        if (newQuantity > MAX_QUANTITY_PER_PRODUCT) {
            throw new InvalidRequestException("At most " + MAX_QUANTITY_PER_PRODUCT + " of one product per cart");
        }
        item.setQuantity(newQuantity);
        return toResponse(cartRepository.save(cart));
    }

    public CartResponseDto removeItem(String userId, String productId) {
        CartEntity cart = cartRepository.findByUserId(userId).orElse(null);
        if (cart == null) {
            return getCart(userId);
        }
        cart.getItems().removeIf(i -> i.getProductId().equals(productId));
        return toResponse(cartRepository.save(cart));
    }

    public void clear(String userId) {
        cartRepository.findByUserId(userId).ifPresent(cart -> {
            cart.getItems().clear();
            cartRepository.save(cart);
        });
    }

    private CartResponseDto toResponse(CartEntity cart) {
        List<CartItemResponseDto> lines = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO.setScale(2);
        for (CartItemEntity item : cart.getItems()) {
            ProductInfo product = productCatalog.findById(item.getProductId()).orElse(null);
            if (product == null) {
                continue; // the product was deleted after it was added; it simply drops out of the cart view
            }
            BigDecimal lineTotal = product.price().multiply(BigDecimal.valueOf(item.getQuantity()));
            lines.add(new CartItemResponseDto(product.id(), product.title(), product.price(),
                    item.getQuantity(), lineTotal));
            total = total.add(lineTotal);
        }
        return new CartResponseDto(lines, total);
    }
}
