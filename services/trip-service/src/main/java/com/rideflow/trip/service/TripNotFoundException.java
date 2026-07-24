package com.rideflow.trip.service;

import java.util.UUID;

public class TripNotFoundException extends RuntimeException {

    public TripNotFoundException(UUID tripId) {
        super("We couldn't find that ride. It may have been removed.");
    }
}
