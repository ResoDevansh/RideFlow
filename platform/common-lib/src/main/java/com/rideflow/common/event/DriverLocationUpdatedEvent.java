package com.rideflow.common.event;

import java.time.Instant;
import java.util.UUID;

public record DriverLocationUpdatedEvent(
        UUID eventId,
        UUID driverId,
        double latitude,
        double longitude,
        Instant timestamp
) {
    public DriverLocationUpdatedEvent(UUID driverId, double latitude, double longitude) {
        this(UUID.randomUUID(), driverId, latitude, longitude, Instant.now());
    }
}
