DROP TABLE IF EXISTS schema_test;

CREATE TABLE merchants (
                           id UUID PRIMARY KEY,
                           name VARCHAR(150) NOT NULL,
                           api_key_hash VARCHAR(255) NOT NULL,
                           status VARCHAR(20) NOT NULL
                               CHECK (status IN ('ACTIVE', 'INACTIVE')),
                           created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE payments (
                          id UUID PRIMARY KEY,
                          merchant_id UUID NOT NULL REFERENCES merchants(id),
                          merchant_order_id VARCHAR(100) NOT NULL,
                          amount BIGINT NOT NULL CHECK (amount > 0),
                          currency VARCHAR(3) NOT NULL,
                          payment_method VARCHAR(30) NOT NULL,
                          capture_mode VARCHAR(20) NOT NULL,
                          status VARCHAR(20) NOT NULL,
                          version BIGINT NOT NULL DEFAULT 0,
                          created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                          updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE payment_attempts (
                                  id UUID PRIMARY KEY,
                                  payment_id UUID NOT NULL REFERENCES payments(id),
                                  attempt_number INT NOT NULL CHECK (attempt_number > 0),
                                  gateway_name VARCHAR(50) NOT NULL,
                                  gateway_reference VARCHAR(150),
                                  status VARCHAR(20) NOT NULL,
                                  failure_code VARCHAR(50),
                                  requested_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                  completed_at TIMESTAMPTZ,

                                  UNIQUE (payment_id, attempt_number),
                                  UNIQUE (gateway_name, gateway_reference)
);

CREATE TABLE idempotency_keys (
                                  id UUID PRIMARY KEY,
                                  merchant_id UUID NOT NULL REFERENCES merchants(id),
                                  idempotency_key VARCHAR(255) NOT NULL,
                                  request_hash VARCHAR(64) NOT NULL,
                                  payment_id UUID NOT NULL UNIQUE REFERENCES payments(id),
                                  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                                  UNIQUE (merchant_id, idempotency_key)
);

CREATE INDEX idx_payments_merchant_created
    ON payments (merchant_id, created_at DESC);