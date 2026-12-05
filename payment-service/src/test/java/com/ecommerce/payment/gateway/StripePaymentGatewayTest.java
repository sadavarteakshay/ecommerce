package com.ecommerce.payment.gateway;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ecommerce.payment.exceptions.GatewayException;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class StripePaymentGatewayTest {

    @Test
    void amountsAreConvertedToCents() {
        assertThat(StripePaymentGateway.toMinorUnits(new BigDecimal("59.97"))).isEqualTo(5997L);
        assertThat(StripePaymentGateway.toMinorUnits(new BigDecimal("10"))).isEqualTo(1000L);
    }

    @Test
    void missingSecretKeyFailsClearly() {
        StripePaymentGateway gateway = new StripePaymentGateway("", "http://ok", "http://cancel");
        assertThatThrownBy(() -> gateway.createCheckout("o1", new BigDecimal("5.00"), "USD", "x"))
                .isInstanceOf(GatewayException.class).hasMessageContaining("STRIPE_SECRET_KEY");
    }

    @Test
    void stripeStatusesMapToOutcomes() {
        assertThat(StripePaymentGateway.outcomeOf("complete", "paid")).isEqualTo(CheckoutOutcome.PAID);
        assertThat(StripePaymentGateway.outcomeOf("expired", "unpaid")).isEqualTo(CheckoutOutcome.EXPIRED);
        assertThat(StripePaymentGateway.outcomeOf("open", "unpaid")).isEqualTo(CheckoutOutcome.STILL_OPEN);
    }
}
