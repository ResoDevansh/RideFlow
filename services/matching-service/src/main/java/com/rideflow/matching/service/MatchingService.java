package com.rideflow.matching.service;

import com.rideflow.common.constants.KafkaTopics;
import com.rideflow.common.enums.DriverStatus;
import com.rideflow.common.event.DriverMatchedEvent;
import com.rideflow.common.event.RideRequestedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.geo.*;
import org.springframework.data.redis.connection.RedisGeoCommands;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.UUID;

@Service
public class MatchingService {

    private static final Logger log = LoggerFactory.getLogger(MatchingService.class);

    private final StringRedisTemplate redisTemplate;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final double searchRadiusKm;
    private final String geoKey;
    private final String statusKeyPrefix;

    public MatchingService(StringRedisTemplate redisTemplate,
                           KafkaTemplate<String, Object> kafkaTemplate,
                           @Value("${rideflow.matching.search-radius-km}") double searchRadiusKm,
                           @Value("${rideflow.matching.geo-key}") String geoKey,
                           @Value("${rideflow.matching.status-key-prefix}") String statusKeyPrefix) {
        this.redisTemplate = redisTemplate;
        this.kafkaTemplate = kafkaTemplate;
        this.searchRadiusKm = searchRadiusKm;
        this.geoKey = geoKey;
        this.statusKeyPrefix = statusKeyPrefix;
    }

    public void matchDriver(RideRequestedEvent event) {
        log.info("Matching driver for tripId={} at ({}, {})",
                event.tripId(), event.pickupLat(), event.pickupLng());

        Optional<NearbyDriver> nearest = findNearestAvailableDriver(
                event.pickupLat(), event.pickupLng());

        if (nearest.isEmpty()) {
            log.warn("No available drivers found for tripId={}", event.tripId());
            return;
        }

        NearbyDriver driver = nearest.get();
        UUID driverId = driver.driverId();

        if (!tryAssignDriver(driverId)) {
            log.warn("Failed to assign driver {} — already taken", driverId);
            return;
        }

        DriverMatchedEvent matchedEvent = new DriverMatchedEvent(
                event.tripId(), driverId,
                driver.latitude(), driver.longitude(), driver.distanceKm());

        kafkaTemplate.send(KafkaTopics.DRIVER_MATCHED, event.tripId().toString(), matchedEvent);
        log.info("Matched driver {} to trip {} (distance: {}km)",
                driverId, event.tripId(), driver.distanceKm());
    }

    private Optional<NearbyDriver> findNearestAvailableDriver(double lat, double lng) {
        Circle searchArea = new Circle(new Point(lng, lat),
                new Distance(searchRadiusKm, Metrics.KILOMETERS));

        GeoResults<RedisGeoCommands.GeoLocation<String>> results =
                redisTemplate.opsForGeo().radius(geoKey, searchArea,
                        RedisGeoCommands.GeoRadiusCommandArgs.newGeoRadiusArgs()
                                .includeCoordinates()
                                .includeDistance()
                                .sortAscending()
                                .limit(10));

        if (results == null) {
            return Optional.empty();
        }

        return results.getContent().stream()
                .filter(r -> isAvailable(r.getContent().getName()))
                .findFirst()
                .map(r -> {
                    RedisGeoCommands.GeoLocation<String> loc = r.getContent();
                    Point point = loc.getPoint();
                    return new NearbyDriver(
                            UUID.fromString(loc.getName()),
                            point.getY(), point.getX(),
                            r.getDistance().getValue()
                    );
                });
    }

    private boolean isAvailable(String driverId) {
        String status = redisTemplate.opsForValue().get(statusKeyPrefix + driverId);
        return DriverStatus.AVAILABLE.name().equals(status);
    }

    private boolean tryAssignDriver(UUID driverId) {
        String statusKey = statusKeyPrefix + driverId;
        String current = redisTemplate.opsForValue().get(statusKey);
        if (DriverStatus.AVAILABLE.name().equals(current)) {
            redisTemplate.opsForValue().set(statusKey, DriverStatus.ASSIGNED.name());
            return true;
        }
        return false;
    }

    private record NearbyDriver(UUID driverId, double latitude, double longitude, double distanceKm) {}
}
