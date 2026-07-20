package com.rideflow.driver.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record DriverProfileResponse(
        UUID id,
        UUID userId,
        String name,
        String phone,
        String vehicleModel,
        String vehiclePlate,
        String licenseNumber,
        BigDecimal rating,
        boolean active,
        Instant createdAt
) {}
