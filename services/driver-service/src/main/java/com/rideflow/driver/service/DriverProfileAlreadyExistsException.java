package com.rideflow.driver.service;

import java.util.UUID;

public class DriverProfileAlreadyExistsException extends RuntimeException {
    public DriverProfileAlreadyExistsException(UUID userId) {
        super("Driver profile already exists for user: " + userId);
    }
}
