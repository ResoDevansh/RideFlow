package com.rideflow.payment.kafka;

import com.rideflow.common.constants.KafkaTopics;
import com.rideflow.common.event.TripStateChangedEvent;
import com.rideflow.payment.service.PaymentService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class TripStateChangedConsumer {

    private static final Logger log = LoggerFactory.getLogger(TripStateChangedConsumer.class);

    private final PaymentService paymentService;

    public TripStateChangedConsumer(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @KafkaListener(
            topics = KafkaTopics.TRIP_STATE_CHANGED,
            groupId = "payment-service",
            properties = "spring.json.value.default.type=com.rideflow.common.event.TripStateChangedEvent"
    )
    public void consume(TripStateChangedEvent event) {
        log.info("Payment service received trip.state.changed: tripId={}, status={}",
                event.tripId(), event.toStatus());
        paymentService.processTripCompleted(event);
    }
}
