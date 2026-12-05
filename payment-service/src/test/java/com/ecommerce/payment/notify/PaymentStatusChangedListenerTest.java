package com.ecommerce.payment.notify;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.ecommerce.payment.entities.PaymentStatus;
import org.junit.jupiter.api.Test;

class PaymentStatusChangedListenerTest {

    private final OrderNotifier notifier = mock(OrderNotifier.class);
    private final PaymentStatusChangedListener listener = new PaymentStatusChangedListener(notifier);

    @Test
    void forwardsTheChangeToOrderService() {
        listener.onChanged(new PaymentStatusChanged("o1", PaymentStatus.SUCCEEDED));
        verify(notifier).paymentStatusChanged("o1", PaymentStatus.SUCCEEDED);
    }

    @Test
    void failureToNotifyIsLoggedNotThrown() {
        doThrow(new RuntimeException("order-service down")).when(notifier)
                .paymentStatusChanged("o1", PaymentStatus.FAILED);
        assertThatCode(() -> listener.onChanged(new PaymentStatusChanged("o1", PaymentStatus.FAILED)))
                .doesNotThrowAnyException();
    }
}
