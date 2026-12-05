-- Carts and orders

CREATE TABLE carts (
    id               CHAR(36)     NOT NULL,
    created_at       DATETIME(6),
    last_modified_at DATETIME(6),
    deleted          BOOLEAN      NOT NULL,
    user_id          VARCHAR(255) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_carts_user UNIQUE (user_id)
);

CREATE TABLE cart_items (
    id               CHAR(36)     NOT NULL,
    created_at       DATETIME(6),
    last_modified_at DATETIME(6),
    deleted          BOOLEAN      NOT NULL,
    cart_id          CHAR(36)     NOT NULL,
    product_id       VARCHAR(255) NOT NULL,
    quantity         INT          NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_cart_items_cart FOREIGN KEY (cart_id) REFERENCES carts (id)
);

CREATE TABLE orders (
    id               CHAR(36)       NOT NULL,
    created_at       DATETIME(6),
    last_modified_at DATETIME(6),
    deleted          BOOLEAN        NOT NULL,
    user_id          VARCHAR(255)   NOT NULL,
    status           VARCHAR(255)   NOT NULL,
    total_amount     DECIMAL(12, 2) NOT NULL,
    currency         VARCHAR(3)     NOT NULL,
    payment_url      VARCHAR(1000),
    PRIMARY KEY (id)
);

CREATE INDEX idx_orders_user ON orders (user_id);

CREATE TABLE order_items (
    id               CHAR(36)       NOT NULL,
    created_at       DATETIME(6),
    last_modified_at DATETIME(6),
    deleted          BOOLEAN        NOT NULL,
    order_id         CHAR(36)       NOT NULL,
    product_id       VARCHAR(255)   NOT NULL,
    title            VARCHAR(255)   NOT NULL,
    unit_price       DECIMAL(12, 2) NOT NULL,
    quantity         INT            NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_order_items_order FOREIGN KEY (order_id) REFERENCES orders (id)
);
