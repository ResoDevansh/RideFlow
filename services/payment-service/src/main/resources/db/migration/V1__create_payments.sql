CREATE TABLE payments (
    id          UUID PRIMARY KEY,
    trip_id     UUID NOT NULL UNIQUE,
    rider_id    UUID NOT NULL,
    amount      DECIMAL(10, 2) NOT NULL,
    status      VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_payments_trip_id ON payments (trip_id);
CREATE INDEX idx_payments_rider_id ON payments (rider_id);

CREATE TABLE payment_outbox (
    id          UUID PRIMARY KEY,
    aggregate_id UUID NOT NULL,
    event_type  VARCHAR(100) NOT NULL,
    payload     TEXT NOT NULL,
    published   BOOLEAN NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_payment_outbox_published ON payment_outbox (published) WHERE published = FALSE;
