package com.rideflow.driver.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record CreateDriverProfileRequest(
        @NotNull UUID userId,
        @NotBlank String name,
        String phone,
        @NotBlank String vehicleModel,
        @NotBlank String vehiclePlate,
        @NotBlank String licenseNumber
) {}
