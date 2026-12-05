-- Baseline schema for product-service (entities + inheritance demo)

CREATE TABLE categories (
    id               CHAR(36)    NOT NULL,
    created_at       DATETIME(6),
    last_modified_at DATETIME(6),
    deleted          BOOLEAN     NOT NULL,
    name             VARCHAR(255) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_categories_name UNIQUE (name)
);

CREATE TABLE products (
    id               CHAR(36)    NOT NULL,
    created_at       DATETIME(6),
    last_modified_at DATETIME(6),
    deleted          BOOLEAN     NOT NULL,
    title            VARCHAR(255) NOT NULL,
    description      VARCHAR(2000),
    price            DOUBLE      NOT NULL,
    image            VARCHAR(255),
    category_id      CHAR(36),
    PRIMARY KEY (id),
    CONSTRAINT fk_products_category FOREIGN KEY (category_id) REFERENCES categories (id)
);

-- Demo: MappedSuperclass
CREATE TABLE ms_mentor (
    id               CHAR(36)    NOT NULL,
    created_at       DATETIME(6),
    last_modified_at DATETIME(6),
    deleted          BOOLEAN     NOT NULL,
    name             VARCHAR(255),
    average_rating   DOUBLE NOT NULL,
    PRIMARY KEY (id)
);

CREATE TABLE ms_student (
    id               CHAR(36)    NOT NULL,
    created_at       DATETIME(6),
    last_modified_at DATETIME(6),
    deleted          BOOLEAN     NOT NULL,
    name             VARCHAR(255),
    batch            VARCHAR(255),
    PRIMARY KEY (id)
);

-- Demo: SINGLE_TABLE
CREATE TABLE st_user (
    id               CHAR(36)    NOT NULL,
    created_at       DATETIME(6),
    last_modified_at DATETIME(6),
    deleted          BOOLEAN     NOT NULL,
    user_type        VARCHAR(31) NOT NULL,
    name             VARCHAR(255),
    average_rating   DOUBLE,
    batch            VARCHAR(255),
    PRIMARY KEY (id)
);

-- Demo: JOINED
CREATE TABLE jt_user (
    id               CHAR(36)    NOT NULL,
    created_at       DATETIME(6),
    last_modified_at DATETIME(6),
    deleted          BOOLEAN     NOT NULL,
    name             VARCHAR(255),
    PRIMARY KEY (id)
);

CREATE TABLE jt_mentor (
    id             CHAR(36) NOT NULL,
    average_rating DOUBLE   NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_jt_mentor_user FOREIGN KEY (id) REFERENCES jt_user (id)
);

CREATE TABLE jt_student (
    id    CHAR(36) NOT NULL,
    batch VARCHAR(255),
    PRIMARY KEY (id),
    CONSTRAINT fk_jt_student_user FOREIGN KEY (id) REFERENCES jt_user (id)
);

-- Demo: TABLE_PER_CLASS
CREATE TABLE tpc_user (
    id               CHAR(36)    NOT NULL,
    created_at       DATETIME(6),
    last_modified_at DATETIME(6),
    deleted          BOOLEAN     NOT NULL,
    name             VARCHAR(255),
    PRIMARY KEY (id)
);

CREATE TABLE tpc_mentor (
    id               CHAR(36)    NOT NULL,
    created_at       DATETIME(6),
    last_modified_at DATETIME(6),
    deleted          BOOLEAN     NOT NULL,
    name             VARCHAR(255),
    average_rating   DOUBLE NOT NULL,
    PRIMARY KEY (id)
);

CREATE TABLE tpc_student (
    id               CHAR(36)    NOT NULL,
    created_at       DATETIME(6),
    last_modified_at DATETIME(6),
    deleted          BOOLEAN     NOT NULL,
    name             VARCHAR(255),
    batch            VARCHAR(255),
    PRIMARY KEY (id)
);

