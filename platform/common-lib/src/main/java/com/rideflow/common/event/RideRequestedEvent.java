package com.rideflow.common.event;

import java.time.Instant;
import java.util.UUID;

public record RideRequestedEvent(
        UUID eventId,
        UUID tripId,
        UUID riderId,
        double pickupLat,
        double pickupLng,
        double dropoffLat,
        double dropoffLng,
        Instant timestamp
) {
    public RideRequestedEvent(UUID tripId, UUID riderId,
                              double pickupLat, double pickupLng,
                              double dropoffLat, double dropoffLng) {
        this(UUID.randomUUID(), tripId, riderId,
                pickupLat, pickupLng, dropoffLat, dropoffLng, Instant.now());
    }
}
