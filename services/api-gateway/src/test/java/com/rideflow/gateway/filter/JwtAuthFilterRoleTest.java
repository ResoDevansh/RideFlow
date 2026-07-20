package com.rideflow.gateway.filter;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

import static org.assertj.core.api.Assertions.assertThat;

class JwtAuthFilterRoleTest {

    @Test
    void riderCanCreateTripButNotAccept() {
        assertThat(JwtAuthFilter.isRoleAllowed("/api/trips", HttpMethod.POST, "RIDER")).isTrue();
        assertThat(JwtAuthFilter.isRoleAllowed("/api/trips/abc/accept", HttpMethod.POST, "RIDER")).isFalse();
    }

    @Test
    void driverCanAcceptButNotCreateTrip() {
        assertThat(JwtAuthFilter.isRoleAllowed("/api/trips/abc/accept", HttpMethod.POST, "DRIVER")).isTrue();
        assertThat(JwtAuthFilter.isRoleAllowed("/api/trips", HttpMethod.POST, "DRIVER")).isFalse();
    }

    @Test
    void driverOwnsLocationWrites() {
        assertThat(JwtAuthFilter.isRoleAllowed("/api/locations/online", HttpMethod.POST, "DRIVER")).isTrue();
        assertThat(JwtAuthFilter.isRoleAllowed("/api/locations/online", HttpMethod.POST, "RIDER")).isFalse();
    }

    @Test
    void bothCanReadTrip() {
        assertThat(JwtAuthFilter.isRoleAllowed("/api/trips/abc", HttpMethod.GET, "RIDER")).isTrue();
        assertThat(JwtAuthFilter.isRoleAllowed("/api/trips/abc", HttpMethod.GET, "DRIVER")).isTrue();
    }
}
