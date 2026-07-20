package com.rideflow.notification.dto;

import java.time.Instant;
import java.util.UUID;

public record NotificationResponse(
        UUID id,
        UUID userId,
        UUID tripId,
        String type,
        String message,
        String channel,
        boolean sent,
        Instant createdAt
) {}
