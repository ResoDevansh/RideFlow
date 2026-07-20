package com.rideflow.driver.controller;

import com.rideflow.driver.dto.CreateDriverProfileRequest;
import com.rideflow.driver.dto.DriverProfileResponse;
import com.rideflow.driver.service.DriverProfileAlreadyExistsException;
import com.rideflow.driver.service.DriverProfileNotFoundException;
import com.rideflow.driver.service.DriverProfileService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/drivers")
public class DriverProfileController {

    private final DriverProfileService service;

    public DriverProfileController(DriverProfileService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DriverProfileResponse createProfile(@Valid @RequestBody CreateDriverProfileRequest request) {
        return service.createProfile(request);
    }

    @GetMapping("/{userId}")
    public DriverProfileResponse getProfile(@PathVariable UUID userId) {
        return service.getByUserId(userId);
    }

    @ExceptionHandler(DriverProfileNotFoundException.class)
    public ProblemDetail handleNotFound(DriverProfileNotFoundException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(DriverProfileAlreadyExistsException.class)
    public ProblemDetail handleConflict(DriverProfileAlreadyExistsException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
    }
}
