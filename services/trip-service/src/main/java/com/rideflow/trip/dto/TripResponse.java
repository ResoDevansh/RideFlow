package com.rideflow.trip.dto;

import com.rideflow.common.enums.TripStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record TripResponse(
        UUID id,
        UUID riderId,
        UUID driverId,
        double pickupLat,
        double pickupLng,
        double dropoffLat,
        double dropoffLng,
        TripStatus status,
        BigDecimal fareAmount,
        Instant createdAt,
        Instant updatedAt
) {}
