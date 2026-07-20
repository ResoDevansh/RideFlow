package com.rideflow.trip.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.Map;

@Component
public class PricingClient {

    private final RestClient restClient;

    public PricingClient(@Value("${rideflow.pricing-service.url}") String pricingServiceUrl) {
        this.restClient = RestClient.builder().baseUrl(pricingServiceUrl).build();
    }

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
}
