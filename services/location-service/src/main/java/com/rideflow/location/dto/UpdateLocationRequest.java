package com.rideflow.location.dto;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record UpdateLocationRequest(
        @NotNull UUID driverId,
        @NotNull Double latitude,
        @NotNull Double longitude
) {}
