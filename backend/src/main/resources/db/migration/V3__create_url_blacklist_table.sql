CREATE TABLE url_blacklist (
    id         BIGSERIAL    PRIMARY KEY,
    domain     VARCHAR(255) NOT NULL,
    reason     VARCHAR(500),
    created_at TIMESTAMP    NOT NULL DEFAULT NOW(),

    CONSTRAINT uk_blacklist_domain UNIQUE (domain)
);
