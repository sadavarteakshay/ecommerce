package com.ecommerce.order;

import static org.assertj.core.api.Assertions.assertThat;

import com.ecommerce.order.entities.CartEntity;
import com.ecommerce.order.entities.CartItemEntity;
import com.ecommerce.order.entities.OrderEntity;
import com.ecommerce.order.entities.OrderItemEntity;
import com.ecommerce.order.entities.OrderStatus;
import com.ecommerce.order.repositories.CartRepository;
import com.ecommerce.order.repositories.OrderRepository;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class OrderServiceApplicationTests {

    @Autowired
    private CartRepository cartRepository;

    @Autowired
    private OrderRepository orderRepository;

    @MockBean
    private JwtDecoder jwtDecoder;

    @Test
    void cartWithItemsIsSavedAndFoundByUser() {
        CartEntity cart = new CartEntity();
        cart.setUserId("user-1");
        CartItemEntity item = new CartItemEntity();
        item.setCart(cart);
        item.setProductId("p1");
        item.setQuantity(2);
        cart.getItems().add(item);
        cartRepository.saveAndFlush(cart);

        CartEntity found = cartRepository.findByUserId("user-1").orElseThrow();
        assertThat(found.getItems()).hasSize(1);
        assertThat(found.getItems().get(0).getQuantity()).isEqualTo(2);
    }

    @Test
    void orderWithItemsKeepsMoneyExact() {
        OrderEntity order = new OrderEntity();
        order.setUserId("user-1");
        order.setTotalAmount(new BigDecimal("59.97"));
        OrderItemEntity line = new OrderItemEntity();
        line.setOrder(order);
        line.setProductId("p1");
        line.setTitle("Backpack");
        line.setUnitPrice(new BigDecimal("19.99"));
        line.setQuantity(3);
        order.getItems().add(line);
        orderRepository.saveAndFlush(order);

        OrderEntity found = orderRepository.findByUserIdOrderByCreatedAtDesc("user-1").get(0);
        assertThat(found.getStatus()).isEqualTo(OrderStatus.CREATED);
        assertThat(found.getTotalAmount()).isEqualByComparingTo("59.97");
        assertThat(found.getItems().get(0).getUnitPrice()).isEqualByComparingTo("19.99");
    }
}
