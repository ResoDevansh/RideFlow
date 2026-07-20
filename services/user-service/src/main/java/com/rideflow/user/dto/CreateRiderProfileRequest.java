package com.rideflow.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record CreateRiderProfileRequest(
        @NotNull UUID userId,
        @NotBlank String name,
        String phone
) {}
