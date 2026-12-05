package com.ecommerce.payment.repositories;

import com.ecommerce.payment.entities.PaymentEntity;
import com.ecommerce.payment.entities.PaymentStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentRepository extends JpaRepository<PaymentEntity, UUID> {

    Optional<PaymentEntity> findByOrderId(String orderId);

    Optional<PaymentEntity> findByProviderReference(String providerReference);

    List<PaymentEntity> findByStatusAndCreatedAtBefore(PaymentStatus status, java.time.LocalDateTime before);

    List<PaymentEntity> findByCreatedAtAfter(java.time.LocalDateTime since);

    List<PaymentEntity> findByStatus(PaymentStatus status);
}
