package com.ecommerce.order.services;

import com.ecommerce.order.clients.ProductCatalog;
import com.ecommerce.order.clients.ProductInfo;
import com.ecommerce.order.dtos.OrderItemResponseDto;
import com.ecommerce.order.dtos.OrderResponseDto;
import com.ecommerce.order.entities.CartEntity;
import com.ecommerce.order.entities.CartItemEntity;
import com.ecommerce.order.entities.OrderEntity;
import com.ecommerce.order.entities.OrderItemEntity;
import com.ecommerce.order.exceptions.InvalidRequestException;
import com.ecommerce.order.exceptions.OrderNotFoundException;
import com.ecommerce.order.repositories.CartRepository;
import com.ecommerce.order.repositories.OrderRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class OrderService {

    private final CartRepository cartRepository;
    private final OrderRepository orderRepository;
    private final ProductCatalog productCatalog;

    public OrderService(CartRepository cartRepository, OrderRepository orderRepository,
                        ProductCatalog productCatalog) {
        this.cartRepository = cartRepository;
        this.orderRepository = orderRepository;
        this.productCatalog = productCatalog;
    }

    /** Turns the user's cart into an order. Prices are copied so later price changes do not alter the order. */
    public OrderResponseDto placeOrder(String userId) {
        CartEntity cart = cartRepository.findByUserId(userId)
                .filter(c -> !c.getItems().isEmpty())
                .orElseThrow(() -> new InvalidRequestException("Your cart is empty"));

        OrderEntity order = new OrderEntity();
        order.setUserId(userId);
        BigDecimal total = BigDecimal.ZERO.setScale(2);
        for (CartItemEntity item : cart.getItems()) {
            ProductInfo product = productCatalog.findById(item.getProductId()).orElseThrow(() ->
                    new InvalidRequestException("Product " + item.getProductId()
                            + " is no longer available; remove it from the cart"));
            OrderItemEntity line = new OrderItemEntity();
            line.setOrder(order);
            line.setProductId(product.id());
            line.setTitle(product.title());
            line.setUnitPrice(product.price());
            line.setQuantity(item.getQuantity());
            order.getItems().add(line);
            total = total.add(product.price().multiply(BigDecimal.valueOf(item.getQuantity())));
        }
        order.setTotalAmount(total);
        OrderEntity saved = orderRepository.save(order);

        cart.getItems().clear();
        cartRepository.save(cart);
        return toDto(saved);
    }

    @Transactional(readOnly = true)
    public List<OrderResponseDto> listOrders(String userId) {
        return orderRepository.findByUserIdOrderByCreatedAtDesc(userId).stream().map(OrderService::toDto).toList();
    }

    /** Another user's order is reported as not found so ids cannot be probed. */
    @Transactional(readOnly = true)
    public OrderResponseDto getOrder(String userId, String orderId) {
        UUID id;
        try {
            id = UUID.fromString(orderId);
        } catch (IllegalArgumentException e) {
            throw new OrderNotFoundException(orderId);
        }
        return orderRepository.findById(id).filter(o -> o.getUserId().equals(userId))
                .map(OrderService::toDto).orElseThrow(() -> new OrderNotFoundException(orderId));
    }

    static OrderResponseDto toDto(OrderEntity o) {
        List<OrderItemResponseDto> items = o.getItems().stream().map(i -> new OrderItemResponseDto(
                i.getProductId(), i.getTitle(), i.getUnitPrice(), i.getQuantity(),
                i.getUnitPrice().multiply(BigDecimal.valueOf(i.getQuantity())))).toList();
        return new OrderResponseDto(o.getId().toString(), o.getStatus(), o.getTotalAmount(), o.getCurrency(),
                o.getPaymentUrl(), o.getCreatedAt(), items);
    }
}
