package com.rideflow.trip.service;

import java.util.UUID;

public class ActiveTripExistsException extends RuntimeException {
    private final UUID activeTripId;

    public ActiveTripExistsException(UUID activeTripId) {
        super("You already have a ride in progress. Complete or cancel it before requesting another.");
        this.activeTripId = activeTripId;
    }

    public UUID getActiveTripId() {
        return activeTripId;
    }
}
