package com.rideflow.trip.service;

import com.rideflow.common.constants.KafkaTopics;
import com.rideflow.common.enums.TripStatus;
import com.rideflow.common.event.DriverMatchedEvent;
import com.rideflow.common.event.RideRequestedEvent;
import com.rideflow.common.event.TripStateChangedEvent;
import com.rideflow.trip.client.PricingClient;
import com.rideflow.trip.dto.CreateTripRequest;
import com.rideflow.trip.dto.TripResponse;
import com.rideflow.trip.model.Trip;
import com.rideflow.trip.model.TripEvent;
import com.rideflow.trip.repository.TripEventRepository;
import com.rideflow.trip.repository.TripRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class TripService {

    private static final Logger log = LoggerFactory.getLogger(TripService.class);

    private static final Map<TripStatus, Set<TripStatus>> TRANSITIONS = Map.of(
            TripStatus.REQUESTED, EnumSet.of(TripStatus.MATCHED, TripStatus.CANCELLED),
            TripStatus.MATCHED, EnumSet.of(TripStatus.ACCEPTED, TripStatus.CANCELLED),
            TripStatus.ACCEPTED, EnumSet.of(TripStatus.ARRIVED, TripStatus.CANCELLED),
            TripStatus.ARRIVED, EnumSet.of(TripStatus.IN_PROGRESS, TripStatus.CANCELLED),
            TripStatus.IN_PROGRESS, EnumSet.of(TripStatus.COMPLETED, TripStatus.CANCELLED)
    );

    private static final Set<TripStatus> ACTIVE_STATUSES = EnumSet.of(
            TripStatus.REQUESTED, TripStatus.MATCHED, TripStatus.ACCEPTED,
            TripStatus.ARRIVED, TripStatus.IN_PROGRESS
    );

    private final TripRepository tripRepository;
    private final TripEventRepository tripEventRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final PricingClient pricingClient;

    public TripService(TripRepository tripRepository,
                       TripEventRepository tripEventRepository,
                       KafkaTemplate<String, Object> kafkaTemplate,
                       PricingClient pricingClient) {
        this.tripRepository = tripRepository;
        this.tripEventRepository = tripEventRepository;
        this.kafkaTemplate = kafkaTemplate;
        this.pricingClient = pricingClient;
    }

    @Transactional
    public TripResponse createTrip(CreateTripRequest request) {
        tripRepository.findFirstByRiderIdAndStatusInOrderByCreatedAtDesc(request.riderId(), ACTIVE_STATUSES)
                .ifPresent(active -> {
                    throw new ActiveTripExistsException(active.getId());
                });

        BigDecimal estimatedFare = pricingClient.estimateFare(
                request.pickupLat(), request.pickupLng(),
                request.dropoffLat(), request.dropoffLng());

        Trip trip = new Trip();
        trip.setRiderId(request.riderId());
        trip.setPickupLat(request.pickupLat());
        trip.setPickupLng(request.pickupLng());
        trip.setDropoffLat(request.dropoffLat());
        trip.setDropoffLng(request.dropoffLng());
        trip.setStatus(TripStatus.REQUESTED);
        trip.setFareAmount(estimatedFare);
        trip = tripRepository.save(trip);

        recordEvent(trip.getId(), "TRIP_CREATED", trip.getStatus().name());
        publishStateChange(trip, null, TripStatus.REQUESTED);

        RideRequestedEvent event = new RideRequestedEvent(
                trip.getId(), trip.getRiderId(),
                trip.getPickupLat(), trip.getPickupLng(),
                trip.getDropoffLat(), trip.getDropoffLng());
        kafkaTemplate.send(KafkaTopics.RIDE_REQUESTED, trip.getId().toString(), event);

        log.info("Trip created: id={}, fare={}", trip.getId(), estimatedFare);
        return toResponse(trip);
    }

    @Transactional(readOnly = true)
    public TripResponse getTrip(UUID tripId) {
        return toResponse(findTrip(tripId));
    }

    @Transactional(readOnly = true)
    public List<TripResponse> getTripsByRider(UUID riderId) {
        return tripRepository.findByRiderIdOrderByCreatedAtDesc(riderId)
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<TripResponse> getTripsByDriver(UUID driverId) {
        return tripRepository.findByDriverIdOrderByCreatedAtDesc(driverId)
                .stream().map(this::toResponse).toList();
    }

    @Transactional
    public TripResponse acceptTrip(UUID tripId, UUID driverId) {
        Trip trip = findTrip(tripId);
        validateDriver(trip, driverId);
        transition(trip, TripStatus.ACCEPTED);
        return toResponse(trip);
    }

    @Transactional
    public TripResponse arriveAtPickup(UUID tripId, UUID driverId) {
        Trip trip = findTrip(tripId);
        validateDriver(trip, driverId);
        transition(trip, TripStatus.ARRIVED);
        return toResponse(trip);
    }

    @Transactional
    public TripResponse startTrip(UUID tripId, UUID driverId) {
        Trip trip = findTrip(tripId);
        validateDriver(trip, driverId);
        transition(trip, TripStatus.IN_PROGRESS);
        return toResponse(trip);
    }

    @Transactional
    public TripResponse completeTrip(UUID tripId, UUID driverId) {
        Trip trip = findTrip(tripId);
        validateDriver(trip, driverId);

        BigDecimal finalFare = pricingClient.estimateFare(
                trip.getPickupLat(), trip.getPickupLng(),
                trip.getDropoffLat(), trip.getDropoffLng());
        trip.setFareAmount(finalFare);

        transition(trip, TripStatus.COMPLETED);
        return toResponse(trip);
    }

    @Transactional
    public TripResponse cancelTrip(UUID tripId, UUID actorId) {
        Trip trip = findTrip(tripId);
        if (trip.getStatus() == TripStatus.COMPLETED || trip.getStatus() == TripStatus.CANCELLED) {
            throw new InvalidTripStateException(trip.getStatus(), TripStatus.CANCELLED);
        }
        transition(trip, TripStatus.CANCELLED);
        log.info("Trip {} cancelled by {}", tripId, actorId);
        return toResponse(trip);
    }

    @Transactional
    public void handleDriverMatched(DriverMatchedEvent event) {
        Trip trip = findTrip(event.tripId());
        if (trip.getStatus() != TripStatus.REQUESTED) {
            log.warn("Trip {} already in status {}, ignoring match", trip.getId(), trip.getStatus());
            return;
        }
        trip.setDriverId(event.driverId());
        transition(trip, TripStatus.MATCHED);
        log.info("Trip {} matched with driver {}", trip.getId(), event.driverId());
    }

    private void transition(Trip trip, TripStatus target) {
        TripStatus current = trip.getStatus();
        Set<TripStatus> allowed = TRANSITIONS.getOrDefault(current, Set.of());
        if (!allowed.contains(target)) {
            throw new InvalidTripStateException(current, target);
        }
        trip.setStatus(target);
        tripRepository.save(trip);
        recordEvent(trip.getId(), "STATUS_CHANGED", current + " -> " + target);
        publishStateChange(trip, current, target);
    }

    private void publishStateChange(Trip trip, TripStatus from, TripStatus to) {
        TripStateChangedEvent event = new TripStateChangedEvent(
                trip.getId(), trip.getRiderId(), trip.getDriverId(),
                from, to, trip.getFareAmount());
        kafkaTemplate.send(KafkaTopics.TRIP_STATE_CHANGED, trip.getId().toString(), event);
    }

    private void recordEvent(UUID tripId, String type, String payload) {
        TripEvent event = new TripEvent();
        event.setTripId(tripId);
        event.setEventType(type);
        event.setPayload(payload);
        tripEventRepository.save(event);
    }

    private Trip findTrip(UUID tripId) {
        return tripRepository.findById(tripId)
                .orElseThrow(() -> new TripNotFoundException(tripId));
    }

    private void validateDriver(Trip trip, UUID driverId) {
        if (trip.getDriverId() == null || !trip.getDriverId().equals(driverId)) {
            throw new InvalidTripStateException(trip.getStatus(), trip.getStatus());
        }
    }

    private TripResponse toResponse(Trip trip) {
        return new TripResponse(
                trip.getId(), trip.getRiderId(), trip.getDriverId(),
                trip.getPickupLat(), trip.getPickupLng(),
                trip.getDropoffLat(), trip.getDropoffLng(),
                trip.getStatus(), trip.getFareAmount(),
                trip.getCreatedAt(), trip.getUpdatedAt()
        );
    }
}
