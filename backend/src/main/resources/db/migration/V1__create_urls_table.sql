CREATE TABLE urls (
    id           BIGSERIAL      PRIMARY KEY,
    short_code   VARCHAR(10)    NOT NULL,
    original_url VARCHAR(2048)  NOT NULL,
    click_count  BIGINT         NOT NULL DEFAULT 0,
    is_active    BOOLEAN        NOT NULL DEFAULT TRUE,
    expires_at   TIMESTAMP      NOT NULL,
    created_at   TIMESTAMP      NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMP      NOT NULL DEFAULT NOW(),

    CONSTRAINT uk_urls_short_code UNIQUE (short_code)
);

CREATE INDEX idx_urls_original_url_expires ON urls (original_url, expires_at) WHERE is_active = TRUE;
CREATE INDEX idx_urls_expires_at ON urls (expires_at) WHERE is_active = TRUE;
