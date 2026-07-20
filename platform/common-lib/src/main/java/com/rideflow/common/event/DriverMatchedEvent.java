package com.rideflow.common.event;

import java.time.Instant;
import java.util.UUID;

public record DriverMatchedEvent(
        UUID eventId,
        UUID tripId,
        UUID driverId,
        double driverLat,
        double driverLng,
        double distanceKm,
        Instant timestamp
) {
    public DriverMatchedEvent(UUID tripId, UUID driverId,
                              double driverLat, double driverLng, double distanceKm) {
        this(UUID.randomUUID(), tripId, driverId,
                driverLat, driverLng, distanceKm, Instant.now());
    }
}
