package com.rideflow.trip.service;

import com.rideflow.common.enums.TripStatus;

public class InvalidTripStateException extends RuntimeException {
    public InvalidTripStateException(TripStatus current, TripStatus target) {
        super("Cannot transition from " + current + " to " + target);
    }
}
