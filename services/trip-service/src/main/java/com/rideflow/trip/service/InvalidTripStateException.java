package com.rideflow.trip.service;

import com.rideflow.common.enums.TripStatus;

public class InvalidTripStateException extends RuntimeException {
    public InvalidTripStateException(TripStatus current, TripStatus target) {
        super("This ride can't move to that step right now. Please refresh to see its latest status.");
    }
}
