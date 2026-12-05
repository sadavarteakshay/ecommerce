-- Users, roles and login sessions

CREATE TABLE roles (
    id               CHAR(36)     NOT NULL,
    created_at       DATETIME(6),
    last_modified_at DATETIME(6),
    deleted          BOOLEAN      NOT NULL,
    name             VARCHAR(255) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_roles_name UNIQUE (name)
);

CREATE TABLE users (
    id               CHAR(36)     NOT NULL,
    created_at       DATETIME(6),
    last_modified_at DATETIME(6),
    deleted          BOOLEAN      NOT NULL,
    email            VARCHAR(255) NOT NULL,
    name             VARCHAR(255) NOT NULL,
    password_hash    VARCHAR(255) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_users_email UNIQUE (email)
);

CREATE TABLE user_roles (
    user_id CHAR(36) NOT NULL,
    role_id CHAR(36) NOT NULL,
    PRIMARY KEY (user_id, role_id),
    CONSTRAINT fk_user_roles_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_user_roles_role FOREIGN KEY (role_id) REFERENCES roles (id)
);

CREATE TABLE sessions (
    id               CHAR(36)     NOT NULL,
    created_at       DATETIME(6),
    last_modified_at DATETIME(6),
    deleted          BOOLEAN      NOT NULL,
    token_id         VARCHAR(255) NOT NULL,
    user_id          CHAR(36)     NOT NULL,
    expires_at       DATETIME(6)  NOT NULL,
    active           BOOLEAN      NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_sessions_token_id UNIQUE (token_id),
    CONSTRAINT fk_sessions_user FOREIGN KEY (user_id) REFERENCES users (id)
);

INSERT INTO roles (id, created_at, last_modified_at, deleted, name)
VALUES ('00000000-0000-0000-0000-000000000001', CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6), FALSE, 'USER'),
       ('00000000-0000-0000-0000-000000000002', CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6), FALSE, 'ADMIN');
