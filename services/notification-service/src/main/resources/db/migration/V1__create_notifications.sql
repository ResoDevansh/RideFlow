CREATE TABLE notifications (
    id          UUID PRIMARY KEY,
    user_id     UUID NOT NULL,
    trip_id     UUID,
    type        VARCHAR(50) NOT NULL,
    message     TEXT NOT NULL,
    channel     VARCHAR(20) NOT NULL DEFAULT 'PUSH',
    sent        BOOLEAN NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_notifications_user_id ON notifications (user_id);
