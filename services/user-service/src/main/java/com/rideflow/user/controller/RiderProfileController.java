package com.rideflow.user.controller;

import com.rideflow.user.dto.CreateRiderProfileRequest;
import com.rideflow.user.dto.RiderProfileResponse;
import com.rideflow.user.service.ProfileAlreadyExistsException;
import com.rideflow.user.service.ProfileNotFoundException;
import com.rideflow.user.service.RiderProfileService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/users")
public class RiderProfileController {

    private final RiderProfileService service;

    public RiderProfileController(RiderProfileService service) {
        this.service = service;
    }

    @PostMapping("/riders")
    @ResponseStatus(HttpStatus.CREATED)
    public RiderProfileResponse createProfile(@Valid @RequestBody CreateRiderProfileRequest request) {
        return service.createProfile(request);
    }

    @GetMapping("/riders/{userId}")
    public RiderProfileResponse getProfile(@PathVariable UUID userId) {
        return service.getByUserId(userId);
    }

    @ExceptionHandler(ProfileNotFoundException.class)
    public ProblemDetail handleNotFound(ProfileNotFoundException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(ProfileAlreadyExistsException.class)
    public ProblemDetail handleConflict(ProfileAlreadyExistsException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
    }
}
