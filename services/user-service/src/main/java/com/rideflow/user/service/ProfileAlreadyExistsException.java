package com.rideflow.user.service;

import java.util.UUID;

public class ProfileAlreadyExistsException extends RuntimeException {
    public ProfileAlreadyExistsException(UUID userId) {
        super("Rider profile already exists for user: " + userId);
    }
}
