package com.rideflow.location.dto;

import java.util.UUID;

public record LocationResponse(
        UUID driverId,
        double latitude,
        double longitude,
        String status
) {}
