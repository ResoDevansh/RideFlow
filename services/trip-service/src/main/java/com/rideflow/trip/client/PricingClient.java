package com.rideflow.trip.client;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;

@Component
public class PricingClient {

    private static final Logger log = LoggerFactory.getLogger(PricingClient.class);
    private static final BigDecimal FALLBACK_BASE_FARE = new BigDecimal("80.00");
    private static final BigDecimal FALLBACK_PER_KM = new BigDecimal("12.00");

    private final RestClient restClient;

    public PricingClient(RestClient.Builder restClientBuilder,
                         @Value("${rideflow.pricing-service.url}") String pricingServiceUrl) {
        this.restClient = restClientBuilder.baseUrl(pricingServiceUrl).build();
    }

    @CircuitBreaker(name = "pricingService", fallbackMethod = "estimateFareFallback")
    public BigDecimal estimateFare(double pickupLat, double pickupLng,
                                   double dropoffLat, double dropoffLng) {
        Map<String, Object> request = Map.of(
                "pickupLat", pickupLat,
                "pickupLng", pickupLng,
                "dropoffLat", dropoffLat,
                "dropoffLng", dropoffLng
        );
        @SuppressWarnings("unchecked")
        Map<String, Object> response = restClient.post()
                .uri("/api/pricing/estimate")
                .body(request)
                .retrieve()
                .body(Map.class);
        if (response == null || response.get("estimatedFare") == null) {
            return BigDecimal.ZERO;
        }
        return new BigDecimal(response.get("estimatedFare").toString());
    }

    @SuppressWarnings("unused")
    private BigDecimal estimateFareFallback(double pickupLat, double pickupLng,
                                            double dropoffLat, double dropoffLng,
                                            Throwable cause) {
        log.warn("Pricing service unavailable; using local haversine fallback: {}", cause.toString());
        double km = haversineKm(pickupLat, pickupLng, dropoffLat, dropoffLng);
        return FALLBACK_BASE_FARE
                .add(FALLBACK_PER_KM.multiply(BigDecimal.valueOf(km)))
                .setScale(2, RoundingMode.HALF_UP);
    }

    private static double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        final double r = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return r * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}
