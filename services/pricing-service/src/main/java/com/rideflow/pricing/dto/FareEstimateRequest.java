package com.rideflow.pricing.dto;

import jakarta.validation.constraints.NotNull;

public record FareEstimateRequest(
        @NotNull Double pickupLat,
        @NotNull Double pickupLng,
        @NotNull Double dropoffLat,
        @NotNull Double dropoffLng
) {}
