package com.rideflow.user.service;

import com.rideflow.user.dto.CreateRiderProfileRequest;
import com.rideflow.user.dto.RiderProfileResponse;
import com.rideflow.user.model.RiderProfile;
import com.rideflow.user.repository.RiderProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class RiderProfileService {

    private final RiderProfileRepository repository;

    public RiderProfileService(RiderProfileRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public RiderProfileResponse createProfile(CreateRiderProfileRequest request) {
        if (repository.findByUserId(request.userId()).isPresent()) {
            throw new ProfileAlreadyExistsException(request.userId());
        }

        RiderProfile profile = new RiderProfile();
        profile.setUserId(request.userId());
        profile.setName(request.name());
        profile.setPhone(request.phone());
        profile = repository.save(profile);
        return toResponse(profile);
    }

    @Transactional(readOnly = true)
    public RiderProfileResponse getByUserId(UUID userId) {
        return repository.findByUserId(userId)
                .map(this::toResponse)
                .orElseThrow(() -> new ProfileNotFoundException(userId));
    }

    private RiderProfileResponse toResponse(RiderProfile profile) {
        return new RiderProfileResponse(
                profile.getId(), profile.getUserId(), profile.getName(),
                profile.getPhone(), profile.getRating(), profile.getCreatedAt()
        );
    }
}
