CREATE TABLE click_logs (
    id         BIGSERIAL      PRIMARY KEY,
    url_id     BIGINT         NOT NULL,
    clicked_at TIMESTAMP      NOT NULL DEFAULT NOW(),
    ip_address VARCHAR(45),
    referer    VARCHAR(2048),
    user_agent VARCHAR(512),

    CONSTRAINT fk_click_logs_url_id FOREIGN KEY (url_id) REFERENCES urls(id)
);

CREATE INDEX idx_click_logs_url_id_clicked_at ON click_logs (url_id, clicked_at);
