package com.rideflow.payment.outbox;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rideflow.common.constants.KafkaTopics;
import com.rideflow.common.event.PaymentCompletedEvent;
import com.rideflow.payment.model.PaymentOutbox;
import com.rideflow.payment.repository.PaymentOutboxRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
public class OutboxPoller {

    private static final Logger log = LoggerFactory.getLogger(OutboxPoller.class);

    private final PaymentOutboxRepository outboxRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public OutboxPoller(PaymentOutboxRepository outboxRepository,
                        KafkaTemplate<String, Object> kafkaTemplate,
                        ObjectMapper objectMapper) {
        this.outboxRepository = outboxRepository;
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
    }

    @Scheduled(fixedDelay = 2000)
    @Transactional
    public void pollAndPublish() {
        List<PaymentOutbox> pending = outboxRepository.findByPublishedFalseOrderByCreatedAtAsc();
        for (PaymentOutbox entry : pending) {
            try {
                if (KafkaTopics.PAYMENT_COMPLETED.equals(entry.getEventType())) {
                    PaymentCompletedEvent event = objectMapper.readValue(
                            entry.getPayload(), PaymentCompletedEvent.class);
                    kafkaTemplate.send(KafkaTopics.PAYMENT_COMPLETED,
                            event.tripId().toString(), event);
                }
                entry.setPublished(true);
                outboxRepository.save(entry);
                log.info("Published outbox event: type={}, aggregateId={}",
                        entry.getEventType(), entry.getAggregateId());
            } catch (Exception e) {
                log.error("Failed to publish outbox entry {}", entry.getId(), e);
            }
        }
    }
}
