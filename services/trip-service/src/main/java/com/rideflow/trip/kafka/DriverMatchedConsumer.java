package com.rideflow.trip.kafka;

import com.rideflow.common.constants.KafkaTopics;
import com.rideflow.common.event.DriverMatchedEvent;
import com.rideflow.trip.service.TripService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class DriverMatchedConsumer {

    private static final Logger log = LoggerFactory.getLogger(DriverMatchedConsumer.class);

    private final TripService tripService;

    public DriverMatchedConsumer(TripService tripService) {
        this.tripService = tripService;
    }

    @KafkaListener(
            topics = KafkaTopics.DRIVER_MATCHED,
            groupId = "trip-service",
            properties = "spring.json.value.default.type=com.rideflow.common.event.DriverMatchedEvent"
    )
    public void consume(DriverMatchedEvent event) {
        log.info("Received driver.matched: tripId={}, driverId={}", event.tripId(), event.driverId());
        tripService.handleDriverMatched(event);
    }
}
