-- Stripe event ids we have already handled. Stripe delivers at least once, so the same event can arrive twice.
CREATE TABLE processed_webhook_events (
    event_id    VARCHAR(255) NOT NULL PRIMARY KEY,
    event_type  VARCHAR(100) NOT NULL,
    received_at DATETIME(6)  NOT NULL
);
