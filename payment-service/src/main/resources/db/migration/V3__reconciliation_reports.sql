-- One row per reconciliation run: what was compared with Stripe and what did not match.
CREATE TABLE reconciliation_reports (
    id               CHAR(36)    NOT NULL PRIMARY KEY,
    created_at       DATETIME(6),
    last_modified_at DATETIME(6),
    deleted          BOOLEAN     NOT NULL,
    checked          INT         NOT NULL,
    fixed            INT         NOT NULL,
    mismatches       INT         NOT NULL,
    errors           INT         NOT NULL,
    details          TEXT
);
