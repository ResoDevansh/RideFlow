package com.rideflow.user.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record RiderProfileResponse(
        UUID id,
        UUID userId,
        String name,
        String phone,
        BigDecimal rating,
        Instant createdAt
) {}
