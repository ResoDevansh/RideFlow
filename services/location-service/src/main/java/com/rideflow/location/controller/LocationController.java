package com.rideflow.location.controller;

import com.rideflow.location.dto.LocationResponse;
import com.rideflow.location.dto.NearbyDriverResponse;
import com.rideflow.location.dto.UpdateLocationRequest;
import com.rideflow.location.service.LocationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/locations")
public class LocationController {

    private final LocationService locationService;

    public LocationController(LocationService locationService) {
        this.locationService = locationService;
    }

    @PostMapping
    public LocationResponse updateLocation(@Valid @RequestBody UpdateLocationRequest request) {
        return locationService.updateLocation(request);
    }

    @GetMapping("/nearby")
    public List<NearbyDriverResponse> findNearby(
            @RequestParam double lat,
            @RequestParam double lng,
            @RequestParam(defaultValue = "5") double radiusKm) {
        return locationService.findNearbyDrivers(lat, lng, radiusKm);
    }

    @PostMapping("/online")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void goOnline(@RequestParam UUID driverId) {
        locationService.goOnline(driverId);
    }

    @PostMapping("/offline")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void goOffline(@RequestParam UUID driverId) {
        locationService.goOffline(driverId);
    }
}
