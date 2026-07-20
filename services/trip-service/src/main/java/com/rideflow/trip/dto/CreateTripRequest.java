package com.rideflow.trip.dto;

import com.rideflow.common.enums.TripStatus;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record CreateTripRequest(
        @NotNull UUID riderId,
        @NotNull Double pickupLat,
        @NotNull Double pickupLng,
        @NotNull Double dropoffLat,
        @NotNull Double dropoffLng
) {}
