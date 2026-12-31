CREATE TABLE IF NOT EXISTS idempotency_keys (
                                                id BIGSERIAL PRIMARY KEY,
                                                idempotency_key VARCHAR(128) NOT NULL,
    order_id BIGINT NOT NULL REFERENCES orders(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_idempotency_key UNIQUE (idempotency_key)
    );