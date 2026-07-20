package com.rideflow.location.dto;

import java.util.UUID;

public record NearbyDriverResponse(
        UUID driverId,
        double latitude,
        double longitude,
        double distanceKm
) {}
