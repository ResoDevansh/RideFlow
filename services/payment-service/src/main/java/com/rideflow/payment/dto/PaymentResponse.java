package com.rideflow.payment.dto;

import com.rideflow.common.enums.PaymentStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PaymentResponse(
        UUID id,
        UUID tripId,
        UUID riderId,
        BigDecimal amount,
        PaymentStatus status,
        Instant createdAt
) {}
