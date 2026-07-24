package com.rideflow.auth.service;

public class AccountDisabledException extends RuntimeException {
    public AccountDisabledException() {
        super("Your account has been disabled. Please contact support.");
    }
}
