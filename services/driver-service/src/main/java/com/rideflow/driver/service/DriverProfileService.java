package com.rideflow.driver.service;

import com.rideflow.driver.dto.CreateDriverProfileRequest;
import com.rideflow.driver.dto.DriverProfileResponse;
import com.rideflow.driver.model.DriverProfile;
import com.rideflow.driver.repository.DriverProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class DriverProfileService {

    private final DriverProfileRepository repository;

    public DriverProfileService(DriverProfileRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public DriverProfileResponse createProfile(CreateDriverProfileRequest request) {
        if (repository.findByUserId(request.userId()).isPresent()) {
            throw new DriverProfileAlreadyExistsException(request.userId());
        }

        DriverProfile profile = new DriverProfile();
        profile.setUserId(request.userId());
        profile.setName(request.name());
        profile.setPhone(request.phone());
        profile.setVehicleModel(request.vehicleModel());
        profile.setVehiclePlate(request.vehiclePlate());
        profile.setLicenseNumber(request.licenseNumber());
        profile = repository.save(profile);
        return toResponse(profile);
    }

    @Transactional(readOnly = true)
    public DriverProfileResponse getByUserId(UUID userId) {
        return repository.findByUserId(userId)
                .map(this::toResponse)
                .orElseThrow(() -> new DriverProfileNotFoundException(userId));
    }

    private DriverProfileResponse toResponse(DriverProfile profile) {
        return new DriverProfileResponse(
                profile.getId(), profile.getUserId(), profile.getName(),
                profile.getPhone(), profile.getVehicleModel(), profile.getVehiclePlate(),
                profile.getLicenseNumber(), profile.getRating(), profile.isActive(),
                profile.getCreatedAt()
        );
    }
}
