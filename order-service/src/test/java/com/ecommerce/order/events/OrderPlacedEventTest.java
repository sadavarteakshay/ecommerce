package com.ecommerce.order.events;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.ecommerce.order.clients.ProductCatalog;
import com.ecommerce.order.clients.ProductInfo;
import com.ecommerce.order.services.CartService;
import com.ecommerce.order.services.OrderService;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@RecordApplicationEvents
class OrderPlacedEventTest {

    @Autowired
    private CartService cartService;

    @Autowired
    private OrderService orderService;

    @Autowired
    private ApplicationEvents events;

    @MockBean
    private ProductCatalog catalog;

    @MockBean
    private JwtDecoder jwtDecoder;

    @Test
    void placingAnOrderPublishesOrderPlaced() {
        when(catalog.findById("p1")).thenReturn(Optional.of(new ProductInfo("p1", "Backpack", new BigDecimal("19.99"))));
        cartService.addItem("u1", "p1", 2);
        var order = orderService.placeOrder("u1");

        DomainEvent event = events.stream(DomainEvent.class).findFirst().orElseThrow();
        assertThat(event.topic()).isEqualTo("order.placed");
        assertThat(event.key()).isEqualTo(order.id());
        OrderPlaced payload = (OrderPlaced) event.payload();
        assertThat(payload.userId()).isEqualTo("u1");
        assertThat(payload.totalAmount()).isEqualByComparingTo("39.98");
        assertThat(payload.itemCount()).isEqualTo(1);
    }
}
