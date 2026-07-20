package com.rideflow.pricing.service;

import com.rideflow.pricing.dto.FareEstimateRequest;
import com.rideflow.pricing.dto.FareEstimateResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalTime;

@Service
public class FareCalculator {

    private final BigDecimal baseFare;
    private final BigDecimal perKmRate;
    private final BigDecimal perMinuteRate;
    private final BigDecimal minimumFare;

    public FareCalculator(
            @Value("${rideflow.pricing.base-fare}") BigDecimal baseFare,
            @Value("${rideflow.pricing.per-km-rate}") BigDecimal perKmRate,
            @Value("${rideflow.pricing.per-minute-rate}") BigDecimal perMinuteRate,
            @Value("${rideflow.pricing.minimum-fare}") BigDecimal minimumFare) {
        this.baseFare = baseFare;
        this.perKmRate = perKmRate;
        this.perMinuteRate = perMinuteRate;
        this.minimumFare = minimumFare;
    }

    public FareEstimateResponse estimate(FareEstimateRequest request) {
        double distanceKm = haversineKm(
                request.pickupLat(), request.pickupLng(),
                request.dropoffLat(), request.dropoffLng());
        double estimatedMinutes = (distanceKm / 30.0) * 60.0;
        double surge = computeSurgeMultiplier();

        BigDecimal fare = baseFare
                .add(perKmRate.multiply(BigDecimal.valueOf(distanceKm)))
                .add(perMinuteRate.multiply(BigDecimal.valueOf(estimatedMinutes)))
                .multiply(BigDecimal.valueOf(surge))
                .setScale(2, RoundingMode.HALF_UP);

        if (fare.compareTo(minimumFare) < 0) {
            fare = minimumFare;
        }

        return new FareEstimateResponse(fare, distanceKm, estimatedMinutes, surge, "INR");
    }

    private double computeSurgeMultiplier() {
        LocalTime now = LocalTime.now();
        if (now.isAfter(LocalTime.of(8, 0)) && now.isBefore(LocalTime.of(10, 0))) return 1.5;
        if (now.isAfter(LocalTime.of(17, 0)) && now.isBefore(LocalTime.of(20, 0))) return 1.5;
        return 1.0;
    }

    static double haversineKm(double lat1, double lng1, double lat2, double lng2) {
        final double R = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}
