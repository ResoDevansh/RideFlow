package com.rideflow.pricing.dto;

import java.math.BigDecimal;

public record FareEstimateResponse(
        BigDecimal estimatedFare,
        double distanceKm,
        double estimatedMinutes,
        double surgeMultiplier,
        String currency
) {}
