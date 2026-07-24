package com.rideflow.trip;

import com.rideflow.common.enums.TripStatus;
import com.rideflow.common.event.DriverMatchedEvent;
import com.rideflow.trip.client.PricingClient;
import com.rideflow.trip.dto.CreateTripRequest;
import com.rideflow.trip.dto.TripResponse;
import com.rideflow.trip.service.ActiveTripExistsException;
import com.rideflow.trip.service.TripService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.KafkaContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.Mockito.when;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class TripLifecycleIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>(
            DockerImageName.parse("postgres:16-alpine"))
            .withDatabaseName("rideflow")
            .withUsername("rideflow")
            .withPassword("rideflow");

    @Container
    static KafkaContainer kafka = new KafkaContainer(
            DockerImageName.parse("confluentinc/cp-kafka:7.5.0"));

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.kafka.bootstrap-servers", kafka::getBootstrapServers);
        registry.add("rideflow.pricing-service.url", () -> "http://localhost:9999");
    }

    @MockBean
    private PricingClient pricingClient;

    @Autowired
    private TripService tripService;

    @Test
    void fullTripLifecycle_fromRequestToComplete() {
        UUID riderId = UUID.randomUUID();
        UUID driverId = UUID.randomUUID();

        when(pricingClient.estimateFare(anyDouble(), anyDouble(), anyDouble(), anyDouble()))
                .thenReturn(new BigDecimal("150.00"));

        CreateTripRequest request = new CreateTripRequest(
                riderId, 12.9716, 77.5946, 12.9352, 77.6245);

        TripResponse created = tripService.createTrip(request);
        assertThat(created.status()).isEqualTo(TripStatus.REQUESTED);
        assertThat(created.fareAmount()).isEqualByComparingTo("150.00");

        tripService.handleDriverMatched(new DriverMatchedEvent(
                created.id(), driverId, 12.9720, 77.5950, 0.5));

        TripResponse matched = tripService.getTrip(created.id());
        assertThat(matched.status()).isEqualTo(TripStatus.MATCHED);
        assertThat(matched.driverId()).isEqualTo(driverId);

        tripService.acceptTrip(created.id(), driverId);
        tripService.arriveAtPickup(created.id(), driverId);
        tripService.startTrip(created.id(), driverId);
        TripResponse completed = tripService.completeTrip(created.id(), driverId);

        assertThat(completed.status()).isEqualTo(TripStatus.COMPLETED);
        assertThat(completed.fareAmount()).isEqualByComparingTo("150.00");
    }

    @Test
    void cancelTrip_fromMatchedState() {
        UUID riderId = UUID.randomUUID();
        UUID driverId = UUID.randomUUID();

        when(pricingClient.estimateFare(anyDouble(), anyDouble(), anyDouble(), anyDouble()))
                .thenReturn(new BigDecimal("100.00"));

        TripResponse created = tripService.createTrip(
                new CreateTripRequest(riderId, 12.97, 77.59, 12.93, 77.62));

        tripService.handleDriverMatched(new DriverMatchedEvent(
                created.id(), driverId, 12.972, 77.595, 0.3));

        TripResponse cancelled = tripService.cancelTrip(created.id(), riderId);
        assertThat(cancelled.status()).isEqualTo(TripStatus.CANCELLED);
    }

    @Test
    void createTrip_rejectsSecondActiveTripForSameRider() {
        UUID riderId = UUID.randomUUID();

        when(pricingClient.estimateFare(anyDouble(), anyDouble(), anyDouble(), anyDouble()))
                .thenReturn(new BigDecimal("120.00"));

        TripResponse first = tripService.createTrip(
                new CreateTripRequest(riderId, 12.97, 77.59, 12.93, 77.62));

        assertThatThrownBy(() -> tripService.createTrip(
                new CreateTripRequest(riderId, 12.97, 77.59, 12.93, 77.62)))
                .isInstanceOf(ActiveTripExistsException.class);

        // After cancelling the active one, a new request should succeed.
        tripService.cancelTrip(first.id(), riderId);
        TripResponse second = tripService.createTrip(
                new CreateTripRequest(riderId, 12.97, 77.59, 12.93, 77.62));
        assertThat(second.status()).isEqualTo(TripStatus.REQUESTED);
    }
}
