package com.rideflow.payment.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rideflow.common.constants.KafkaTopics;
import com.rideflow.common.enums.PaymentStatus;
import com.rideflow.common.enums.TripStatus;
import com.rideflow.common.event.PaymentCompletedEvent;
import com.rideflow.common.event.TripStateChangedEvent;
import com.rideflow.payment.dto.PaymentResponse;
import com.rideflow.payment.model.Payment;
import com.rideflow.payment.model.PaymentOutbox;
import com.rideflow.payment.repository.PaymentOutboxRepository;
import com.rideflow.payment.repository.PaymentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final PaymentRepository paymentRepository;
    private final PaymentOutboxRepository outboxRepository;
    private final ObjectMapper objectMapper;

    public PaymentService(PaymentRepository paymentRepository,
                          PaymentOutboxRepository outboxRepository,
                          ObjectMapper objectMapper) {
        this.paymentRepository = paymentRepository;
        this.outboxRepository = outboxRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void processTripCompleted(TripStateChangedEvent event) {
        if (event.toStatus() != TripStatus.COMPLETED) {
            return;
        }
        if (paymentRepository.findByTripId(event.tripId()).isPresent()) {
            log.warn("Payment already exists for trip {}", event.tripId());
            return;
        }

        Payment payment = new Payment();
        payment.setTripId(event.tripId());
        payment.setRiderId(event.riderId());
        payment.setAmount(event.fareAmount());
        payment.setStatus(PaymentStatus.CAPTURED);
        payment = paymentRepository.save(payment);

        PaymentCompletedEvent completedEvent = new PaymentCompletedEvent(
                payment.getId(), payment.getTripId(), payment.getRiderId(),
                payment.getAmount(), payment.getStatus());

        try {
            PaymentOutbox outbox = new PaymentOutbox();
            outbox.setAggregateId(payment.getId());
            outbox.setEventType(KafkaTopics.PAYMENT_COMPLETED);
            outbox.setPayload(objectMapper.writeValueAsString(completedEvent));
            outboxRepository.save(outbox);
        } catch (Exception e) {
            throw new RuntimeException("Failed to write payment outbox", e);
        }

        log.info("Payment captured for trip {}: {}", event.tripId(), event.fareAmount());
    }

    @Transactional(readOnly = true)
    public PaymentResponse getByTripId(UUID tripId) {
        Payment payment = paymentRepository.findByTripId(tripId)
                .orElseThrow(() -> new PaymentNotFoundException(tripId));
        return toResponse(payment);
    }

    private PaymentResponse toResponse(Payment payment) {
        return new PaymentResponse(
                payment.getId(), payment.getTripId(), payment.getRiderId(),
                payment.getAmount(), payment.getStatus(), payment.getCreatedAt()
        );
    }
}
