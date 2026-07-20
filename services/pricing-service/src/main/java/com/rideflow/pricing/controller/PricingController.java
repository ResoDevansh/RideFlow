package com.rideflow.pricing.controller;

import com.rideflow.pricing.dto.FareEstimateRequest;
import com.rideflow.pricing.dto.FareEstimateResponse;
import com.rideflow.pricing.service.FareCalculator;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/pricing")
public class PricingController {

    private final FareCalculator fareCalculator;

    public PricingController(FareCalculator fareCalculator) {
        this.fareCalculator = fareCalculator;
    }

    @PostMapping("/estimate")
    public FareEstimateResponse estimate(@Valid @RequestBody FareEstimateRequest request) {
        return fareCalculator.estimate(request);
    }
}
