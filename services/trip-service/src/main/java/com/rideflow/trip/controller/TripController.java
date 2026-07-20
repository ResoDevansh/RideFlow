package com.rideflow.trip.controller;

import com.rideflow.trip.dto.CreateTripRequest;
import com.rideflow.trip.dto.TripResponse;
import com.rideflow.trip.service.InvalidTripStateException;
import com.rideflow.trip.service.TripService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/trips")
public class TripController {

    private final TripService tripService;

    public TripController(TripService tripService) {
        this.tripService = tripService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TripResponse createTrip(@Valid @RequestBody CreateTripRequest request) {
        return tripService.createTrip(request);
    }

    @GetMapping("/{tripId}")
    public TripResponse getTrip(@PathVariable UUID tripId) {
        return tripService.getTrip(tripId);
    }

    @GetMapping("/rider/{riderId}")
    public List<TripResponse> getTripsByRider(@PathVariable UUID riderId) {
        return tripService.getTripsByRider(riderId);
    }

    @GetMapping("/driver/{driverId}")
    public List<TripResponse> getTripsByDriver(@PathVariable UUID driverId) {
        return tripService.getTripsByDriver(driverId);
    }

    @PostMapping("/{tripId}/accept")
    public TripResponse acceptTrip(@PathVariable UUID tripId,
                                   @RequestParam UUID driverId) {
        return tripService.acceptTrip(tripId, driverId);
    }

    @PostMapping("/{tripId}/arrive")
    public TripResponse arriveAtPickup(@PathVariable UUID tripId,
                                       @RequestParam UUID driverId) {
        return tripService.arriveAtPickup(tripId, driverId);
    }

    @PostMapping("/{tripId}/start")
    public TripResponse startTrip(@PathVariable UUID tripId,
                                  @RequestParam UUID driverId) {
        return tripService.startTrip(tripId, driverId);
    }

    @PostMapping("/{tripId}/complete")
    public TripResponse completeTrip(@PathVariable UUID tripId,
                                     @RequestParam UUID driverId) {
        return tripService.completeTrip(tripId, driverId);
    }

    @PostMapping("/{tripId}/cancel")
    public TripResponse cancelTrip(@PathVariable UUID tripId,
                                   @RequestParam UUID actorId) {
        return tripService.cancelTrip(tripId, actorId);
    }
}
