-- Who to email: filled from user.signed-up events, because only user-service owns user data.
CREATE TABLE user_contacts (
    user_id          VARCHAR(36)  NOT NULL PRIMARY KEY,
    email            VARCHAR(255) NOT NULL,
    name             VARCHAR(255) NOT NULL,
    created_at       DATETIME(6)
);

-- One row per email we tried to send. (event_key, type) is unique so a redelivered Kafka message
-- cannot send the same email twice.
CREATE TABLE notifications (
    id          CHAR(36)      NOT NULL PRIMARY KEY,
    created_at  DATETIME(6),
    event_key   VARCHAR(64)   NOT NULL,
    type        VARCHAR(30)   NOT NULL,
    recipient   VARCHAR(255),
    subject     VARCHAR(255),
    status      VARCHAR(20)   NOT NULL,
    error       VARCHAR(1000),
    CONSTRAINT uk_notifications_event UNIQUE (event_key, type)
);
