CREATE TABLE rider_profiles (
    id          UUID PRIMARY KEY,
    user_id     UUID NOT NULL UNIQUE,
    name        VARCHAR(100) NOT NULL,
    phone       VARCHAR(20),
    rating      DECIMAL(3, 2) NOT NULL DEFAULT 5.00,
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_rider_profiles_user_id ON rider_profiles (user_id);
