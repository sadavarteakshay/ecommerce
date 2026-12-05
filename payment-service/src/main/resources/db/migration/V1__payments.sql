CREATE TABLE payments (
    id                 CHAR(36)       NOT NULL PRIMARY KEY,
    created_at         DATETIME(6),
    last_modified_at   DATETIME(6),
    deleted            BOOLEAN        NOT NULL,
    order_id           VARCHAR(36)    NOT NULL,
    user_id            VARCHAR(36)    NOT NULL,
    amount             DECIMAL(12, 2) NOT NULL,
    currency           VARCHAR(3)     NOT NULL,
    status             VARCHAR(20)    NOT NULL,
    provider_reference VARCHAR(255),
    payment_url        VARCHAR(1024),
    CONSTRAINT uk_payments_order UNIQUE (order_id),
    CONSTRAINT uk_payments_provider_ref UNIQUE (provider_reference)
);

CREATE INDEX idx_payments_status ON payments (status);
