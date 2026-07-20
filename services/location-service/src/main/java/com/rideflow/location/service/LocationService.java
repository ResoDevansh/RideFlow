package com.rideflow.location.service;

import com.rideflow.common.constants.KafkaTopics;
import com.rideflow.common.enums.DriverStatus;
import com.rideflow.common.event.DriverLocationUpdatedEvent;
import com.rideflow.location.dto.LocationResponse;
import com.rideflow.location.dto.NearbyDriverResponse;
import com.rideflow.location.dto.UpdateLocationRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.geo.*;
import org.springframework.data.redis.connection.RedisGeoCommands;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class LocationService {

    private static final Logger log = LoggerFactory.getLogger(LocationService.class);

    private final StringRedisTemplate redisTemplate;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final String geoKey;
    private final String statusKeyPrefix;

    public LocationService(StringRedisTemplate redisTemplate,
                             KafkaTemplate<String, Object> kafkaTemplate,
                             @Value("${rideflow.location.geo-key}") String geoKey,
                             @Value("${rideflow.location.status-key-prefix}") String statusKeyPrefix) {
        this.redisTemplate = redisTemplate;
        this.kafkaTemplate = kafkaTemplate;
        this.geoKey = geoKey;
        this.statusKeyPrefix = statusKeyPrefix;
    }

    public LocationResponse updateLocation(UpdateLocationRequest request) {
        String driverId = request.driverId().toString();

        redisTemplate.opsForGeo().add(geoKey,
                new Point(request.longitude(), request.latitude()), driverId);

        String statusKey = statusKeyPrefix + driverId;
        if (!Boolean.TRUE.equals(redisTemplate.hasKey(statusKey))) {
            redisTemplate.opsForValue().set(statusKey, DriverStatus.AVAILABLE.name());
        }

        DriverLocationUpdatedEvent event = new DriverLocationUpdatedEvent(
                request.driverId(), request.latitude(), request.longitude());
        kafkaTemplate.send(KafkaTopics.DRIVER_LOCATION_UPDATED, driverId, event);

        log.info("Updated location for driver {}: ({}, {})", driverId, request.latitude(), request.longitude());

        String status = redisTemplate.opsForValue().get(statusKey);
        return new LocationResponse(request.driverId(), request.latitude(), request.longitude(), status);
    }

    public List<NearbyDriverResponse> findNearbyDrivers(double lat, double lng, double radiusKm) {
        Circle searchArea = new Circle(new Point(lng, lat),
                new Distance(radiusKm, Metrics.KILOMETERS));

        GeoResults<RedisGeoCommands.GeoLocation<String>> results =
                redisTemplate.opsForGeo().radius(geoKey, searchArea,
                        RedisGeoCommands.GeoRadiusCommandArgs.newGeoRadiusArgs()
                                .includeCoordinates()
                                .includeDistance()
                                .sortAscending());

        if (results == null) {
            return List.of();
        }

        return results.getContent().stream()
                .filter(r -> isAvailable(r.getContent().getName()))
                .map(r -> {
                    RedisGeoCommands.GeoLocation<String> loc = r.getContent();
                    Point point = loc.getPoint();
                    return new NearbyDriverResponse(
                            UUID.fromString(loc.getName()),
                            point.getY(), point.getX(),
                            r.getDistance().getValue()
                    );
                })
                .toList();
    }

    private boolean isAvailable(String driverId) {
        String status = redisTemplate.opsForValue().get(statusKeyPrefix + driverId);
        return DriverStatus.AVAILABLE.name().equals(status);
    }

    public void goOnline(UUID driverId) {
        redisTemplate.opsForValue().set(statusKeyPrefix + driverId, DriverStatus.AVAILABLE.name());
        log.info("Driver {} is now ONLINE", driverId);
    }

    public void goOffline(UUID driverId) {
        redisTemplate.opsForValue().set(statusKeyPrefix + driverId, DriverStatus.OFFLINE.name());
        redisTemplate.opsForGeo().remove(geoKey, driverId.toString());
        log.info("Driver {} is now OFFLINE", driverId);
    }
}
