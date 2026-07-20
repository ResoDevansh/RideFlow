package com.rideflow.driver.service;

import java.util.UUID;

public class DriverProfileNotFoundException extends RuntimeException {
    public DriverProfileNotFoundException(UUID userId) {
        super("Driver profile not found for user: " + userId);
    }
}
