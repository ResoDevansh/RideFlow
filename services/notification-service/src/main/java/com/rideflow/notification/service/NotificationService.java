package com.rideflow.notification.service;

import com.rideflow.notification.dto.NotificationResponse;
import com.rideflow.notification.model.Notification;
import com.rideflow.notification.repository.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository repository;

    public NotificationService(NotificationRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public void send(UUID userId, UUID tripId, String type, String message) {
        Notification notification = new Notification();
        notification.setUserId(userId);
        notification.setTripId(tripId);
        notification.setType(type);
        notification.setMessage(message);
        notification.setSent(true);
        repository.save(notification);
        log.info("[NOTIFICATION] userId={}, type={}, message={}", userId, type, message);
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> getByUserId(UUID userId) {
        return repository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::toResponse)
                .toList();
    }

    private NotificationResponse toResponse(Notification n) {
        return new NotificationResponse(
                n.getId(), n.getUserId(), n.getTripId(),
                n.getType(), n.getMessage(), n.getChannel(),
                n.isSent(), n.getCreatedAt()
        );
    }
}
