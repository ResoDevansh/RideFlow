package com.rideflow.common.event;

import com.rideflow.common.enums.TripStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record TripStateChangedEvent(
        UUID eventId,
        UUID tripId,
        UUID riderId,
        UUID driverId,
        TripStatus fromStatus,
        TripStatus toStatus,
        BigDecimal fareAmount,
        Instant timestamp
) {
    public TripStateChangedEvent(UUID tripId, UUID riderId, UUID driverId,
                                 TripStatus fromStatus, TripStatus toStatus,
                                 BigDecimal fareAmount) {
        this(UUID.randomUUID(), tripId, riderId, driverId,
                fromStatus, toStatus, fareAmount, Instant.now());
    }
}
