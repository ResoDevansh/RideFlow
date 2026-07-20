CREATE TABLE driver_profiles (
    id              UUID PRIMARY KEY,
    user_id         UUID NOT NULL UNIQUE,
    name            VARCHAR(100) NOT NULL,
    phone           VARCHAR(20),
    vehicle_model   VARCHAR(100) NOT NULL,
    vehicle_plate   VARCHAR(20) NOT NULL,
    license_number  VARCHAR(50) NOT NULL,
    rating          DECIMAL(3, 2) NOT NULL DEFAULT 5.00,
    active          BOOLEAN NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_driver_profiles_user_id ON driver_profiles (user_id);
