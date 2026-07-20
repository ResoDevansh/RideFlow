package com.rideflow.auth.dto;

import com.rideflow.common.enums.UserRole;
import java.util.UUID;

public record AuthResponse(
        UUID userId,
        String email,
        UserRole role,
        String token
) {}
