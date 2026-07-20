package com.rideflow.notification.kafka;

import com.rideflow.common.constants.KafkaTopics;
import com.rideflow.common.event.DriverMatchedEvent;
import com.rideflow.common.event.PaymentCompletedEvent;
import com.rideflow.common.event.TripStateChangedEvent;
import com.rideflow.notification.service.NotificationService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class NotificationConsumers {

    private final NotificationService notificationService;

    public NotificationConsumers(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @KafkaListener(
            topics = KafkaTopics.DRIVER_MATCHED,
            groupId = "notification-service",
            properties = "spring.json.value.default.type=com.rideflow.common.event.DriverMatchedEvent"
    )
    public void onDriverMatched(DriverMatchedEvent event) {
        notificationService.send(event.driverId(), event.tripId(),
                "DRIVER_MATCHED", "You have been matched to a new ride!");
    }

    @KafkaListener(
            topics = KafkaTopics.TRIP_STATE_CHANGED,
            groupId = "notification-service",
            properties = "spring.json.value.default.type=com.rideflow.common.event.TripStateChangedEvent"
    )
    public void onTripStateChanged(TripStateChangedEvent event) {
        String message = switch (event.toStatus()) {
            case ACCEPTED -> "Your driver is on the way!";
            case ARRIVED -> "Your driver has arrived at the pickup point.";
            case IN_PROGRESS -> "Your ride has started. Enjoy the trip!";
            case COMPLETED -> "Your ride is complete. Thank you for riding with RideFlow!";
            case CANCELLED -> "Your ride has been cancelled.";
            default -> "Trip status updated to " + event.toStatus();
        };
        notificationService.send(event.riderId(), event.tripId(),
                "TRIP_" + event.toStatus(), message);
        if (event.driverId() != null) {
            notificationService.send(event.driverId(), event.tripId(),
                    "TRIP_" + event.toStatus(), message);
        }
    }

    @KafkaListener(
            topics = KafkaTopics.PAYMENT_COMPLETED,
            groupId = "notification-service",
            properties = "spring.json.value.default.type=com.rideflow.common.event.PaymentCompletedEvent"
    )
    public void onPaymentCompleted(PaymentCompletedEvent event) {
        notificationService.send(event.riderId(), event.tripId(),
                "PAYMENT_COMPLETED",
                "Payment of INR " + event.amount() + " processed successfully.");
    }
}
