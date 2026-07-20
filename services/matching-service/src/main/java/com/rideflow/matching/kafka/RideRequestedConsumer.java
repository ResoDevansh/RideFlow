package com.rideflow.matching.kafka;

import com.rideflow.common.constants.KafkaTopics;
import com.rideflow.common.event.RideRequestedEvent;
import com.rideflow.matching.service.MatchingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class RideRequestedConsumer {

    private static final Logger log = LoggerFactory.getLogger(RideRequestedConsumer.class);

    private final MatchingService matchingService;

    public RideRequestedConsumer(MatchingService matchingService) {
        this.matchingService = matchingService;
    }

    @KafkaListener(
            topics = KafkaTopics.RIDE_REQUESTED,
            groupId = "matching-service",
            properties = "spring.json.value.default.type=com.rideflow.common.event.RideRequestedEvent"
    )
    public void consume(RideRequestedEvent event) {
        log.info("Received ride.requested: tripId={}", event.tripId());
        matchingService.matchDriver(event);
    }
}
