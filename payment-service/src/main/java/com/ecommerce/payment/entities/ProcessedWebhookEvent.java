package com.ecommerce.payment.entities;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "processed_webhook_events")
public class ProcessedWebhookEvent {

    /** The Stripe event id (evt_...). */
    @Id
    private String eventId;

    private String eventType;

    private LocalDateTime receivedAt = LocalDateTime.now();

    public ProcessedWebhookEvent(String eventId, String eventType) {
        this.eventId = eventId;
        this.eventType = eventType;
    }
}
