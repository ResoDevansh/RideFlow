package com.rideflow.common.constants;

public final class KafkaTopics {

    public static final String RIDE_REQUESTED = "ride.requested";
    public static final String DRIVER_MATCHED = "driver.matched";
    public static final String DRIVER_LOCATION_UPDATED = "driver.location.updated";
    public static final String TRIP_STATE_CHANGED = "trip.state.changed";
    public static final String PAYMENT_COMPLETED = "payment.completed";
    public static final String NOTIFICATION_SEND = "notification.send";

    private KafkaTopics() {}
}
