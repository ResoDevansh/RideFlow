package com.rideflow.user.service;

import java.util.UUID;

public class ProfileNotFoundException extends RuntimeException {
    public ProfileNotFoundException(UUID userId) {
        super("Rider profile not found for user: " + userId);
    }
}
