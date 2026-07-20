package com.rideflow.trip.repository;

import com.rideflow.trip.model.TripEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface TripEventRepository extends JpaRepository<TripEvent, UUID> {
}
