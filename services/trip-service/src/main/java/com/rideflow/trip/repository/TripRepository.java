package com.rideflow.trip.repository;

import com.rideflow.common.enums.TripStatus;
import com.rideflow.trip.model.Trip;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TripRepository extends JpaRepository<Trip, UUID> {
    List<Trip> findByRiderIdOrderByCreatedAtDesc(UUID riderId);
    List<Trip> findByDriverIdOrderByCreatedAtDesc(UUID driverId);
    Optional<Trip> findFirstByRiderIdAndStatusInOrderByCreatedAtDesc(UUID riderId, Collection<TripStatus> statuses);
}
