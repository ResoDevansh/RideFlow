package com.rideflow.location.kafka;

import com.rideflow.common.constants.KafkaTopics;
import com.rideflow.common.enums.DriverStatus;
import com.rideflow.common.enums.TripStatus;
import com.rideflow.common.event.TripStateChangedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class TripStateDriverStatusConsumer {

    private static final Logger log = LoggerFactory.getLogger(TripStateDriverStatusConsumer.class);

    private final StringRedisTemplate redisTemplate;
    private final String statusKeyPrefix;

    public TripStateDriverStatusConsumer(StringRedisTemplate redisTemplate,
                                         @Value("${rideflow.location.status-key-prefix}") String statusKeyPrefix) {
        this.redisTemplate = redisTemplate;
        this.statusKeyPrefix = statusKeyPrefix;
    }

    @KafkaListener(
            topics = KafkaTopics.TRIP_STATE_CHANGED,
            groupId = "location-service",
            properties = "spring.json.value.default.type=com.rideflow.common.event.TripStateChangedEvent"
    )
    public void consume(TripStateChangedEvent event) {
        if (event.driverId() == null) return;

        String statusKey = statusKeyPrefix + event.driverId();
        TripStatus to = event.toStatus();

        if (to == TripStatus.IN_PROGRESS) {
            redisTemplate.opsForValue().set(statusKey, DriverStatus.ON_TRIP.name());
            log.info("Driver {} status -> ON_TRIP", event.driverId());
        } else if (to == TripStatus.COMPLETED || to == TripStatus.CANCELLED) {
            redisTemplate.opsForValue().set(statusKey, DriverStatus.AVAILABLE.name());
            log.info("Driver {} status -> AVAILABLE", event.driverId());
        }
    }
}
