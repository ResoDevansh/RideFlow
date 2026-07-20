package com.rideflow.payment.service;

import java.util.UUID;

public class PaymentNotFoundException extends RuntimeException {
    public PaymentNotFoundException(UUID tripId) {
        super("Payment not found for trip: " + tripId);
    }
}
