package com.rideflow.common.event;

import com.rideflow.common.enums.PaymentStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PaymentCompletedEvent(
        UUID eventId,
        UUID paymentId,
        UUID tripId,
        UUID riderId,
        BigDecimal amount,
        PaymentStatus status,
        Instant timestamp
) {
    public PaymentCompletedEvent(UUID paymentId, UUID tripId, UUID riderId,
                                 BigDecimal amount, PaymentStatus status) {
        this(UUID.randomUUID(), paymentId, tripId, riderId, amount, status, Instant.now());
    }
}
